package cn.djzhwq.site.controller;

import cn.djzhwq.site.auth.AuthInterceptor;
import cn.djzhwq.site.common.BizException;
import cn.djzhwq.site.common.R;
import cn.djzhwq.site.entity.SysUser;
import cn.djzhwq.site.mapper.SysUserMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端当前账号：昵称与密码修改。
 * 路径在 /api/admin/** 下，由 AuthInterceptor 统一鉴权。
 */
@RestController
@RequestMapping("/api/admin/account")
public class AdminAccountController {

    private final SysUserMapper userMapper;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AdminAccountController(SysUserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @GetMapping
    public R<AccountVo> info(HttpServletRequest request) {
        SysUser user = current(request);
        return R.ok(new AccountVo(user.getUsername(), displayName(user)));
    }

    @PutMapping("/profile")
    public R<AccountVo> updateProfile(@RequestBody ProfileReq req, HttpServletRequest request) {
        String nickname = req.getNickname() == null ? "" : req.getNickname().trim();
        if (nickname.isEmpty()) {
            throw new BizException("昵称不能为空");
        }
        if (nickname.length() > 30) {
            throw new BizException("昵称不能超过 30 个字符");
        }
        SysUser user = current(request);
        SysUser patch = new SysUser();
        patch.setId(user.getId());
        patch.setNickname(nickname);
        userMapper.updateById(patch);
        return R.ok(new AccountVo(user.getUsername(), nickname));
    }

    @PutMapping("/password")
    public R<Void> updatePassword(@RequestBody PasswordReq req, HttpServletRequest request) {
        if (req.getOldPassword() == null || req.getOldPassword().isEmpty()) {
            throw new BizException("请输入原密码");
        }
        if (req.getNewPassword() == null || req.getNewPassword().length() < 6) {
            throw new BizException("新密码至少 6 位");
        }
        if (req.getNewPassword().length() > 64) {
            throw new BizException("新密码不能超过 64 位");
        }
        SysUser user = current(request);
        if (!encoder.matches(req.getOldPassword(), user.getPassword())) {
            throw new BizException("原密码不正确");
        }
        if (encoder.matches(req.getNewPassword(), user.getPassword())) {
            throw new BizException("新密码不能与原密码相同");
        }
        SysUser patch = new SysUser();
        patch.setId(user.getId());
        patch.setPassword(encoder.encode(req.getNewPassword()));
        userMapper.updateById(patch);
        return R.ok();
    }

    private SysUser current(HttpServletRequest request) {
        Long uid = (Long) request.getAttribute(AuthInterceptor.USER_KEY);
        SysUser user = uid == null ? null : userMapper.selectById(uid);
        if (user == null) {
            throw new BizException("用户不存在，请重新登录");
        }
        return user;
    }

    private String displayName(SysUser user) {
        return user.getNickname() != null && !user.getNickname().isBlank()
                ? user.getNickname()
                : user.getUsername();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AccountVo {
        private String username;
        private String nickname;
    }

    @Data
    public static class ProfileReq {
        private String nickname;
    }

    @Data
    public static class PasswordReq {
        private String oldPassword;
        private String newPassword;
    }
}
