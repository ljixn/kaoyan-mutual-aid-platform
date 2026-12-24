package com.qing.controller;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.qing.common.R;
import com.qing.entity.AdminEntity;
import com.qing.service.AdminService;
import com.qing.service.TokenService;
import com.qing.dto.AccountDto;
import com.qing.dto.LoginRequest;
import com.qing.dto.UserView;
import com.qing.security.*;
import javax.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.security.SecureRandom;
import java.util.Date;


@RestController
@RequestMapping("/admin")
public class AdminController {

    private static final char[] TEMPORARY_PASSWORD_ALPHABET =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789".toCharArray();
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Autowired
    private AdminService adminService;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private PasswordService passwordService;

    /**
     * 登录
     * @param account
     * @param password
     * @param request
     * @return
     */
    @PostMapping(value = "/login")
    public R login(@Valid @RequestBody LoginRequest request) {
        String account = request.getAccount();
        String password = request.getPassword();
        AdminEntity admin = adminService.selectOne(new EntityWrapper<AdminEntity>().eq("account", account));
        if(admin==null || !passwordService.matches(password, admin.getPassword())) {
            throw new ApiException(401, "账号或密码不正确");
        }

        if (passwordService.needsUpgrade(admin.getPassword())) {
            admin.setPassword(passwordService.encode(password));
            if (!adminService.updateById(admin)) {
                throw new ApiException(500, "登录凭证升级失败，请重试");
            }
        }

        String token = tokenService.generateToken(admin.getId(),account, "admin", "admin");
        return R.ok().put("token", token);
    }


    /**
     * 注册
     * @param admin
     * @return
     */
    @PostMapping(value = "/register")
    public R register(@Valid @RequestBody AccountDto.AdminRegister request){
        AdminEntity admin = new AdminEntity();
        admin.setUserName(request.getUserName());
        admin.setAccount(request.getAccount());
        admin.setPassword(passwordService.encode(request.getPassword()));
        admin.setEmail(request.getEmail());
        if(adminService.selectOne(new EntityWrapper<AdminEntity>().eq("account", admin.getAccount())) !=null) {
            throw new ApiException(409, "用户已存在");
        }
        Long uId = new Date().getTime();
        admin.setId(uId);
        admin.setCreatedTime(new Date());
        adminService.insert(admin);
        return R.ok();
    }

    /**
     * 退出
     * @param request
     * @return
     */
    @PostMapping(value = "logout")
    public R logout(HttpServletRequest request) {
        tokenService.revokeToken(CurrentUser.id(request), "admin");
        return R.ok("退出成功");
    }

    /**
     * 密码重置
     * @param account
     * @param response
     * @return
     */
    @PostMapping(value = "/resetPass")
    public R resetPass(@RequestParam String account, HttpServletResponse response){
        AdminEntity admin = adminService.selectOne(new EntityWrapper<AdminEntity>().eq("account", account));
        if(admin==null) {
            return R.error("账号不存在");
        }
        String temporaryPassword = generateTemporaryPassword();
        admin.setPassword(passwordService.encode(temporaryPassword));
        if (!adminService.update(admin, null)) {
            return R.error("密码重置失败");
        }
        response.setHeader("Cache-Control", "no-store");
        return R.ok("临时密码仅在本次响应中展示").put("temporaryPassword", temporaryPassword);
    }

    private String generateTemporaryPassword() {
        StringBuilder password = new StringBuilder(20);
        for (int index = 0; index < 20; index++) {
            password.append(TEMPORARY_PASSWORD_ALPHABET[SECURE_RANDOM.nextInt(TEMPORARY_PASSWORD_ALPHABET.length)]);
        }
        return password.toString();
    }

    /**
     * 获取登录用户信息
     * @param request
     * @return
     */
    @RequestMapping("/session")
    public R getCurrUser(HttpServletRequest request){
        AdminEntity admin = adminService.selectById(CurrentUser.id(request));
        if (admin == null) {
            throw new ApiException(404, "用户不存在");
        }
        return R.ok().put("data", UserView.of(admin));
    }

    /**
     * 修改用户信息
     * @param user
     * @return
     */
    @RequestMapping("/update")
    public R update(@Valid @RequestBody AccountDto.AdminUpdate request, HttpServletRequest servletRequest){
        AdminEntity user = adminService.selectById(CurrentUser.id(servletRequest));
        if (user == null) {
            throw new ApiException(404, "用户不存在");
        }
        user.setUserName(request.getUserName());
        user.setAvatar(request.getAvatar());
        user.setGender(request.getGender());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        adminService.updateById(user);//全部更新
        return R.ok();
    }

}
