package com.qing.controller;

import com.qing.common.R;
import com.qing.dto.PasswordChangeRequest;
import com.qing.entity.AdminEntity;
import com.qing.entity.StudentEntity;
import com.qing.entity.TeacherEntity;
import com.qing.security.ApiException;
import com.qing.security.CurrentUser;
import com.qing.security.PasswordService;
import com.qing.service.AdminService;
import com.qing.service.StudentService;
import com.qing.service.TeacherService;
import com.qing.service.TokenService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;

@RestController
@RequestMapping("/account")
public class PasswordController {

    private final StudentService studentService;
    private final TeacherService teacherService;
    private final AdminService adminService;
    private final PasswordService passwordService;
    private final TokenService tokenService;

    public PasswordController(StudentService studentService, TeacherService teacherService, AdminService adminService,
                              PasswordService passwordService, TokenService tokenService) {
        this.studentService = studentService;
        this.teacherService = teacherService;
        this.adminService = adminService;
        this.passwordService = passwordService;
        this.tokenService = tokenService;
    }

    @PostMapping("/password")
    public R changePassword(@Valid @RequestBody PasswordChangeRequest requestBody, HttpServletRequest request) {
        Long id = CurrentUser.id(request);
        String role = CurrentUser.role(request);
        String storedPassword;
        if ("student".equals(role)) {
            StudentEntity entity = studentService.selectById(id);
            if (entity == null) throw new ApiException(404, "用户不存在");
            storedPassword = entity.getPassword();
            verifyOldPassword(requestBody.getOldPassword(), storedPassword);
            entity.setPassword(passwordService.encode(requestBody.getNewPassword()));
            studentService.updateById(entity);
        } else if ("teacher".equals(role)) {
            TeacherEntity entity = teacherService.selectById(id);
            if (entity == null) throw new ApiException(404, "用户不存在");
            storedPassword = entity.getPassword();
            verifyOldPassword(requestBody.getOldPassword(), storedPassword);
            entity.setPassword(passwordService.encode(requestBody.getNewPassword()));
            teacherService.updateById(entity);
        } else if ("admin".equals(role)) {
            AdminEntity entity = adminService.selectById(id);
            if (entity == null) throw new ApiException(404, "用户不存在");
            storedPassword = entity.getPassword();
            verifyOldPassword(requestBody.getOldPassword(), storedPassword);
            entity.setPassword(passwordService.encode(requestBody.getNewPassword()));
            adminService.updateById(entity);
        } else {
            throw new ApiException(403, "无权修改密码");
        }
        tokenService.revokeToken(id, role);
        return R.ok("密码修改成功，请重新登录");
    }

    private void verifyOldPassword(String oldPassword, String storedPassword) {
        if (!passwordService.matches(oldPassword, storedPassword)) {
            throw new ApiException(400, "原密码错误");
        }
    }
}
