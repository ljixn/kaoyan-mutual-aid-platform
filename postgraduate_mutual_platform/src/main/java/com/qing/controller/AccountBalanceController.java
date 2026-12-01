package com.qing.controller;

import com.qing.common.R;
import com.qing.dto.RechargeRequest;
import com.qing.entity.StudentEntity;
import com.qing.entity.TeacherEntity;
import com.qing.security.ApiException;
import com.qing.security.CurrentUser;
import com.qing.service.StudentService;
import com.qing.service.TeacherService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.math.BigDecimal;

@RestController
@RequestMapping("/account")
@ConditionalOnProperty(name = "app.demo-recharge-enabled", havingValue = "true")
public class AccountBalanceController {

    private final StudentService studentService;
    private final TeacherService teacherService;

    public AccountBalanceController(StudentService studentService, TeacherService teacherService) {
        this.studentService = studentService;
        this.teacherService = teacherService;
    }

    @PostMapping("/recharge")
    @Transactional
    public R recharge(@Valid @RequestBody RechargeRequest requestBody, HttpServletRequest request) {
        BigDecimal amount = requestBody.getAmount();
        if ("student".equals(CurrentUser.role(request))) {
            StudentEntity student = studentService.selectById(CurrentUser.id(request));
            if (student == null) throw new ApiException(404, "用户不存在");
            student.setMoney(balance(student.getMoney()).add(amount));
            studentService.updateById(student);
            return R.ok("测试充值成功，未连接真实支付渠道");
        }
        if ("teacher".equals(CurrentUser.role(request))) {
            TeacherEntity teacher = teacherService.selectById(CurrentUser.id(request));
            if (teacher == null) throw new ApiException(404, "用户不存在");
            teacher.setMoney(balance(teacher.getMoney()).add(amount));
            teacherService.updateById(teacher);
            return R.ok("测试充值成功，未连接真实支付渠道");
        }
        throw new ApiException(403, "仅考生或教师可充值");
    }

    private BigDecimal balance(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
