package com.crm.order;

import com.crm.common.BusinessException;
import com.fasterxml.jackson.databind.*;
import java.util.*;

final class ProductAttributes {
    private static final ObjectMapper JSON=new ObjectMapper();
    static void template(JsonNode attrs) {
        if(attrs==null) return;
        if(!attrs.isArray()) throw new BusinessException("属性模板必须为数组");
        var codes=new HashSet<String>();
        for(var a:attrs) {
            if(a.path("code").asText().isBlank() || a.path("name").asText().isBlank() || !codes.add(a.path("code").asText()))
                throw new BusinessException("属性编码和名称不能为空，编码不能重复");
            if(!List.of("text","number","integer","select").contains(a.path("type").asText()))
                throw new BusinessException("不支持的属性类型");
        }
    }
    static void values(String template,JsonNode values) {
        // 价格页未提交属性时保留原值；产品页总是提交属性对象。
        if(values==null) return;
        if(!values.isObject()) throw new BusinessException("产品属性必须为JSON对象");
        try {
            var attrs=JSON.readTree(template==null ? "[]" : template);
            var codes=new HashSet<String>();
            for(var a:attrs) {
                String code=a.path("code").asText(),type=a.path("type").asText();codes.add(code);
                var v=values.get(code);
                if(v==null || v.isNull() || v.isTextual() && v.asText().isBlank()) {
                    if(a.path("required").asBoolean()) throw new BusinessException(a.path("name").asText()+"为必填属性");
                    continue;
                }
                if(type.equals("number") && !v.isNumber() || type.equals("integer") && !v.isIntegralNumber() || List.of("text","select").contains(type) && !v.isTextual())
                    throw new BusinessException(a.path("name").asText()+"的属性类型不正确");
                var options=a.get("options");
                if(type.equals("select") && options!=null && options.isArray() && !options.isEmpty()) {
                    boolean found=false; for(var option:options) if(option.asText().equals(v.asText())) found=true;
                    if(!found) throw new BusinessException("请选择有效的属性选项");
                }
            }
            var names=values.fieldNames();while(names.hasNext()) if(!codes.contains(names.next())) throw new BusinessException("包含未定义的产品属性");
        } catch(com.fasterxml.jackson.core.JsonProcessingException e) {throw new BusinessException("属性模板格式错误");}
    }
    static void packings(JsonNode rows) {
        if(rows==null) return;
        if(!rows.isArray()) throw new BusinessException("包装单位必须为数组");
        var units=new HashSet<String>();
        for(var row:rows) if(row.path("unit").asText().isBlank() || !units.add(row.path("unit").asText()) || !row.path("quantity").isNumber() || row.path("quantity").asDouble()<=0)
            throw new BusinessException("包装单位不能为空或重复，换算数量必须大于0");
    }
}
