package com.crm.attachment;
import com.crm.auth.*;
import com.crm.common.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;

@Service @RequiredArgsConstructor
public class AttachmentService {
 public static final long MAX_FILE=10L*1024*1024,MAX_BUSINESS=100L*1024*1024;
 public static final int MAX_ACTIVE=20;
 private final AttachmentMapper db; private final BusinessAccess access; private final DataScope scope;
 private static Long id(Object o){return o==null?null:((Number)o).longValue();}
 private static void check(boolean valid,String message){if(!valid)throw new BusinessException(message);}
 public record Reference(String type,Long target,Long owner,String label){}
 private Map<String,Object> related(String type,Long target){return switch(type){case "SHIPMENT"->db.shipment(target);case "RECEIPT"->db.receipt(target);case "REFUND"->db.refund(target);default->null;};}
 private Reference reference(String type,Long target,boolean lock){
  check(type!=null&&List.of("CONTRACT","ORDER","SHIPMENT","RECEIPT","REFUND").contains(type)&&target!=null&&target>0,"附件业务类型或编号无效");
  Map<String,Object> row;
  if(type.equals("CONTRACT"))row=lock?db.lockContract(target):db.contract(target);
  else if(type.equals("ORDER"))row=lock?db.lockOrder(target):db.order(target);
  else{row=related(type,target);if(row!=null&&lock){var parent=db.lockOrder(id(row.get("order_id")));row=parent==null?null:related(type,target);}}
  check(row!=null&&access.allowed(type.equals("CONTRACT")?"/api/contracts":"/api/sales-orders","GET")&&scope.readOrder(id(row.get("owner_id"))),"关联业务不存在或超出当前数据范围");
  return new Reference(type,target,id(row.get("owner_id")),String.valueOf(row.get("label")));
 }
 private boolean canWrite(Reference r){if(access.admin())return true;return switch(r.type()){
  case "RECEIPT","REFUND"->access.roleCodes().contains("ROLE_FINANCE");
  case "SHIPMENT"->access.roleCodes().stream().anyMatch(x->List.of("ROLE_ORDER_SPECIALIST","ROLE_PRODUCT_ADMIN").contains(x));
  default->scope.writeOrder(r.owner())&&(access.sales()||access.roleCodes().stream().anyMatch(x->List.of("ROLE_OPERATOR","ROLE_ORDER_SPECIALIST").contains(x)));
 };}
 private boolean canRemove(Reference r,Map<String,Object> row){return canWrite(r)&&(access.admin()||Objects.equals(id(row.get("uploaded_by")),access.employeeId()));}
 private Map<String,Object> decorate(Reference r,Map<String,Object> source){var row=new HashMap<>(source);row.put("canRemove",canRemove(r,row)&&"正常".equals(row.get("status")));row.put("canRestore",canRemove(r,row)&&"已移除".equals(row.get("status")));return row;}
 public Map<String,Object> list(String type,Long target){var r=reference(type,target,false);return Map.of("items",db.list(type,target).stream().map(x->decorate(r,x)).toList(),"canUpload",canWrite(r),"label",r.label(),"maxFile",MAX_FILE,"maxActive",MAX_ACTIVE,"maxBusiness",MAX_BUSINESS,"usage",db.usage(type,target));}
 public record Validated(String name,String media,byte[] bytes,String hash){}
 private static String hash(byte[] bytes){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));}catch(Exception e){throw new IllegalStateException(e);}}
 public static Validated validate(MultipartFile file){
  check(file!=null&&!file.isEmpty()&&file.getSize()<=MAX_FILE,"请选择10MB以内的PDF、PNG或JPG文件");String name=file.getOriginalFilename();check(name!=null&&!name.isBlank()&&name.length()<=180&&name.chars().noneMatch(c->c<32||c==127||c=='/'||c=='\\'||c==':'),"文件名无效，长度须在180字以内且不能包含路径或控制字符");String lower=name.toLowerCase(Locale.ROOT);byte[] bytes;try{bytes=file.getBytes();}catch(Exception e){throw new BusinessException("文件读取失败，请重新选择");}check(bytes.length>0&&bytes.length<=MAX_FILE,"文件大小超出限制");String media;
  if(lower.endsWith(".pdf")){check(bytes.length>12&&new String(bytes,0,5,StandardCharsets.US_ASCII).equals("%PDF-")&&new String(bytes,Math.max(0,bytes.length-4096),Math.min(bytes.length,4096),StandardCharsets.ISO_8859_1).contains("%%EOF"),"PDF内容或文件尾无效");media="application/pdf";}
  else{
   boolean png=lower.endsWith(".png"),jpeg=lower.endsWith(".jpg")||lower.endsWith(".jpeg");check(png||jpeg,"仅支持PDF、PNG、JPG附件");boolean signature=png?bytes.length>8&&Arrays.equals(Arrays.copyOf(bytes,8),new byte[]{(byte)137,80,78,71,13,10,26,10}):bytes.length>3&&(bytes[0]&255)==255&&(bytes[1]&255)==216&&(bytes[2]&255)==255;check(signature,"文件扩展名与实际图片内容不符");
   try(var input=ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))){var readers=ImageIO.getImageReaders(input);check(readers.hasNext(),"图片内容无效");var reader=readers.next();try{reader.setInput(input,true,true);check((long)reader.getWidth(0)*reader.getHeight(0)<=20000000,"图片像素过大，请压缩至2000万像素以内");check(reader.read(0)!=null,"图片内容无效");}finally{reader.dispose();}}catch(BusinessException e){throw e;}catch(Exception e){throw new BusinessException("图片损坏或格式无效");}media=png?"image/png":"image/jpeg";
  }
  return new Validated(name,media,bytes,hash(bytes));
 }
 @Transactional(isolation=Isolation.READ_COMMITTED) public Map<String,Object> upload(String type,Long target,MultipartFile file,String remark,String key){
  var initial=reference(type,target,false);check(canWrite(initial),"没有该类业务凭证的上传权限");check(remark==null||remark.length()<=300,"附件说明最多300字");check(key!=null&&key.matches("[a-zA-Z0-9-]{16,64}"),"上传请求标识无效，请重新选择文件");var v=validate(file);var r=reference(type,target,true);check(canWrite(r),"业务归属或上传权限已变化");var usage=db.usage(type,target);check(id(usage.get("active"))<MAX_ACTIVE,"单条业务最多保留20个有效附件");check(id(usage.get("bytes"))+v.bytes().length<=MAX_BUSINESS,"该业务附件累计已达100MB，请联系管理员归档处理");
  var row=new HashMap<String,Object>();row.put("key",key);row.put("type",type);row.put("target",target);row.put("name",v.name());row.put("media",v.media());row.put("size",v.bytes().length);row.put("hash",v.hash());row.put("remark",remark==null?"":remark.trim());row.put("employee",access.employeeId());try{db.insert(row);}catch(org.springframework.dao.DuplicateKeyException e){throw new BusinessException("该文件上传请求已处理，请刷新附件列表");}Long aid=id(row.get("id"));for(int offset=0,number=0;offset<v.bytes().length;offset+=1024*1024,number++)db.chunk(aid,number,Arrays.copyOfRange(v.bytes(),offset,Math.min(offset+1024*1024,v.bytes().length)));db.event(aid,"上传",remark==null||remark.isBlank()?"上传业务凭证":remark.trim(),access.employeeId());return decorate(r,db.get(aid));
 }
 private Map<String,Object> get(Long aid){var a=db.get(aid);check(a!=null,"附件不存在或无访问权限");return a;}
 private Reference source(Map<String,Object> a,boolean lock){return reference(a.get("business_type").toString(),id(a.get("business_id")),lock);}
 public List<Map<String,Object>> events(Long aid){var a=get(aid);source(a,false);return db.events(aid);}
 public record FileBody(String name,String media,byte[] bytes){}
 @Transactional(isolation=Isolation.READ_COMMITTED) public FileBody content(Long aid,boolean preview){var a=get(aid);source(a,true);a=db.lock(aid);check("正常".equals(a.get("status")),"附件已移除，请先恢复后读取");check(id(a.get("byte_size"))>0&&id(a.get("byte_size"))<=MAX_FILE,"附件大小记录异常，请联系管理员核对");var output=new java.io.ByteArrayOutputStream();int expected=0;for(var chunk:db.chunks(aid)){byte[] part=(byte[])chunk.get("chunk_data");check(id(chunk.get("chunk_no"))==expected++&&part!=null&&part.length>0&&part.length<=1024*1024&&output.size()+(long)part.length<=MAX_FILE,"附件分块校验失败");output.writeBytes(part);}byte[] bytes=output.toByteArray();check(bytes.length==id(a.get("byte_size"))&&Objects.equals(hash(bytes),a.get("sha256")),"附件内容校验失败，请联系管理员核对");db.event(aid,preview?"预览":"下载","按当前业务权限读取附件",access.employeeId());return new FileBody(a.get("original_name").toString(),a.get("media_type").toString(),bytes);}
 public record Note(String reason){}
 @Transactional(isolation=Isolation.READ_COMMITTED) public void change(Long aid,String why,boolean restore){check(why!=null&&!why.isBlank()&&why.length()<=450,"请填写450字以内的操作原因");var initial=get(aid);var r=source(initial,true);var a=db.lock(aid);check(canRemove(r,a),"仅有维护权限的上传人或系统管理员可移除、恢复附件");if(restore){check(id(db.usage(r.type(),r.target()).get("active"))<MAX_ACTIVE,"有效附件已达20个，请先移除其他附件");check(db.restore(aid)==1,"附件状态已变化，请刷新");}else check(db.remove(aid,access.employeeId(),why.trim())==1,"附件状态已变化，请刷新");db.event(aid,restore?"恢复":"移除",why.trim(),access.employeeId());}
}
