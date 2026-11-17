package com.crm.auth;

import com.crm.common.BusinessException;
import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.util.Base64;

public final class AvatarImages {
    private AvatarImages() {}
    public static void validate(String avatar) {
        try {
            String prefix="data:image/png;base64,";
            if (!avatar.startsWith(prefix) || avatar.length()>500000) throw new IllegalArgumentException();
            var image=ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(avatar.substring(prefix.length()))));
            if (image==null || image.getWidth()!=256 || image.getHeight()!=256) throw new IllegalArgumentException();
        } catch (Exception e) {
            throw new BusinessException("请先将头像裁剪为256×256像素PNG图片");
        }
    }
}
