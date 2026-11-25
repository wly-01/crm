package com.crm.auth;

import com.crm.common.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {
    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;
    private final BusinessAccess businessAccess;
    private final AuthMapper authMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 预检请求直接放行
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return unauthorized(response, "未登录或登录已过期");
        }

        try {
            Claims claims = jwtUtil.parse(header.substring(7));
            LoginUser user = new LoginUser();
            user.setEmployeeId(Long.valueOf(claims.getSubject()));
            var employee=authMapper.sessionEmployee(user.getEmployeeId());
            if (employee==null) return unauthorized(response,"员工不存在");
            if (!jwtUtil.currentCredentials(claims, employee.getPasswordHash())) return unauthorized(response,"密码已变更或登录凭证已失效，请重新登录");
            if(employee.getStatus()!=1 || employee.getEmploymentStatus()!=1) return unauthorized(response,"账号已停用，请联系管理员");
            user.setEmployeeNo(claims.get("employeeNo", String.class));
            user.setName(claims.get("name", String.class));
            LoginContext.set(user);
            String path=request.getRequestURI().substring(request.getContextPath().length());
            if (!businessAccess.allowed(path,request.getMethod())) {
                LoginContext.clear();
                response.setStatus(403);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write(objectMapper.writeValueAsString(new ApiResponse<>(403,"没有该操作权限",null)));
                return false;
            }
            return true;
        } catch (Exception e) {
            return unauthorized(response, "登录凭证无效，请重新登录");
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        LoginContext.clear();
    }

    private boolean unauthorized(HttpServletResponse response, String message) throws Exception {
        LoginContext.clear();
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(new ApiResponse<>(401, message, null)));
        return false;
    }
}
