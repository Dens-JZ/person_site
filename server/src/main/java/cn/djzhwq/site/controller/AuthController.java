package cn.djzhwq.site.controller;

import cn.djzhwq.site.auth.AuthInterceptor;
import cn.djzhwq.site.auth.JwtUtil;
import cn.djzhwq.site.common.BizException;
import cn.djzhwq.site.common.R;
import cn.djzhwq.site.entity.SysUser;
import cn.djzhwq.site.mapper.SysUserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 登录认证
 */
@RestController
public class AuthController {

    private final SysUserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final BCryptEncoderHolder encoder = new BCryptEncoderHolder();

    public AuthController(SysUserMapper userMapper, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/api/auth/login")
    public R<LoginVo> login(@RequestBody LoginReq req) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, req.getUsername()));
        if (user == null || !encoder.matches(req.getPassword(), user.getPassword())) {
            throw new BizException("用户名或密码错误");
        }
        LoginVo vo = new LoginVo();
        vo.setToken(jwtUtil.createToken(user.getId(), user.getUsername()));
        vo.setName(user.getNickname() != null ? user.getNickname() : user.getUsername());
        return R.ok(vo);
    }

    @GetMapping("/api/auth/me")
    public R<MeVo> me(jakarta.servlet.http.HttpServletRequest request) {
        Long uid = (Long) request.getAttribute(AuthInterceptor.USER_KEY);
        String username = (String) request.getAttribute("auth_username");
        MeVo vo = new MeVo();
        vo.setUid(uid);
        vo.setUsername(username);
        return R.ok(vo);
    }

    @Data
    public static class LoginReq {
        @NotBlank(message = "不能为空")
        private String username;
        @NotBlank(message = "不能为空")
        private String password;
    }

    @Data
    public static class LoginVo {
        private String token;
        private String name;
    }

    @Data
    public static class MeVo {
        private Long uid;
        private String username;
    }

    /** 单例 BCrypt */
    private static class BCryptEncoderHolder extends BCryptPasswordEncoder {
    }
}
