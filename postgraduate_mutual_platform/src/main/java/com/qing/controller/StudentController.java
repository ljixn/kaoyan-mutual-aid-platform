package com.qing.controller;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.qing.common.R;
import com.qing.entity.StudentEntity;
import com.qing.service.StudentService;
import com.qing.service.TokenService;
import com.qing.utils.MPUtil;
import com.qing.utils.PageUtils;
import com.qing.dto.AccountDto;
import com.qing.dto.LoginRequest;
import com.qing.dto.ResourceRequest;
import com.qing.dto.UserView;
import com.qing.security.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.Date;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @Author QingShuai
 * @Date 2023 05 02
 **/
@RestController
@RequestMapping("/student")
public class StudentController {

    @Autowired
    private StudentService studentService;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private PasswordService passwordService;

    @Autowired
    private AccountSupport accountSupport;

    @Autowired
    private OwnershipService ownershipService;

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
        StudentEntity student = studentService.selectOne(new EntityWrapper<StudentEntity>().eq("account", account));
        if(student==null || !passwordService.matches(password, student.getPassword())) {
            throw new ApiException(401, "账号或密码不正确");
        }
        if (passwordService.needsUpgrade(student.getPassword())) {
            student.setPassword(passwordService.encode(password));
            if (!studentService.updateById(student)) {
                throw new ApiException(500, "登录凭证升级失败，请重试");
            }
        }
        String token = tokenService.generateToken(student.getId(), account,"student", "student" );
        return R.ok().put("token", token);
    }

    /**
     * 跳转后台
     * @param account
     * @param request
     * @return
     */
    /**
     * 退出
     * @param request
     * @return
     */
    @PostMapping("/logout")
    public R logout(HttpServletRequest request) {
        tokenService.revokeToken(CurrentUser.id(request), "student");
        return R.ok("退出成功");
    }

    /**
     * 获取用户的session用户信息
     */
    @RequestMapping("/session")
    public R getCurrUser(HttpServletRequest request){
        if (!"student".equals(CurrentUser.role(request)) && !CurrentUser.isAdmin(request)) {
            throw new ApiException(403, "无权访问该账户");
        }
        return R.ok().put("data", UserView.of(requireStudent(CurrentUser.id(request))));
    }

    /**
     * 注册
     */
    @RequestMapping("/register")
    public R register(@Valid @RequestBody AccountDto.StudentRegister request){
        if(studentService.selectOne(new EntityWrapper<StudentEntity>().eq("account", request.getAccount())) != null) {
            throw new ApiException(409, "注册用户已存在");
        }
        StudentEntity studentEntity = accountSupport.register(request);
        studentEntity.setId(new Date().getTime());
        studentEntity.setCreatedTime(new Date());
       studentService.insert(studentEntity);
        return R.ok();
    }

    /**
     * 修改
     */
    @RequestMapping("/update")
    public R update(@Valid @RequestBody AccountDto.StudentUpdate requestBody, HttpServletRequest request){
        boolean admin = CurrentUser.isAdmin(request);
        Long id = admin && requestBody.getId() != null ? requestBody.getId() : CurrentUser.id(request);
        if (!admin && !"student".equals(CurrentUser.role(request))) {
            throw new ApiException(403, "无权修改该账户");
        }
        StudentEntity studentEntity = requireStudent(id);
        accountSupport.update(studentEntity, requestBody, admin);
        studentService.updateById(studentEntity);//全部更新
        return R.ok();
    }

    /**
     * 后端列表
     */
    @RequestMapping("/page")
    public R page(@RequestParam Map<String, Object> params, StudentEntity student, HttpServletRequest request){
        Map<String, Object> safeParams = RequestQuery.sanitize(params, "userName", "account", "major", "phone");
        EntityWrapper<StudentEntity> ew = new EntityWrapper<StudentEntity>();
        PageUtils page = studentService.queryPage(safeParams, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, student), safeParams), safeParams));
        page.setList(page.getList().stream().map(item -> UserView.of((StudentEntity)item)).collect(Collectors.toList()));
        return R.ok().put("data", page);
    }

    @RequestMapping("/delete")
    public R delete(@Valid @RequestBody ResourceRequest.Ids request){
        studentService.deleteBatchIds(request.getIds());
        return R.ok();
    }

    @RequestMapping("/info/{id}")
    public R info(@PathVariable("id") Long id, HttpServletRequest request){
        ownershipService.requireAdmin(request);
        return R.ok().put("data", UserView.of(requireStudent(id)));
    }

    /**
     * 后端保存
     */
    @RequestMapping("/save")
    public R save(@Valid @RequestBody AccountDto.StudentRegister request){
        return register(request);
    }

    private StudentEntity requireStudent(Long id) {
        StudentEntity student = studentService.selectById(id);
        if (student == null) {
            throw new ApiException(404, "用户不存在");
        }
        return student;
    }

}
