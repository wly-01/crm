package com.crm.auth;

import com.crm.common.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;

@RestController
@RequiredArgsConstructor
public class AvatarController {
    private final AuthMapper mapper;
    @PostMapping("/api/auth/avatar")
    public ApiResponse<String> upload(@RequestParam MultipartFile file) throws IOException {
        if (file.isEmpty() || file.getSize()>2*1024*1024) throw new BusinessException("请选择2MB以内的头像图片");
        var image=ImageIO.read(file.getInputStream());
        if (image==null) throw new BusinessException("请上传PNG或JPG等有效图片");
        var thumbnail=new BufferedImage(256,256,BufferedImage.TYPE_INT_ARGB);
        var graphics=thumbnail.createGraphics();
        graphics.drawImage(image,0,0,256,256,null);
        graphics.dispose();
        var output=new ByteArrayOutputStream();
        ImageIO.write(thumbnail,"png",output);
        String avatar="data:image/png;base64,"+Base64.getEncoder().encodeToString(output.toByteArray());
        return ApiResponse.ok(avatar);
    }
}
