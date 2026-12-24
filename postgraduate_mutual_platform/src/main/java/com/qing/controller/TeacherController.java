package com.qing.controller;


import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.qing.common.R;
import com.qing.entity.TeacherEntity;
import com.qing.service.TeacherService;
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
@RequestMapping("/teacher")
public class TeacherController {

    @Autowired
    private TeacherService teacherService;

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
        TeacherEntity teacher = teacherService.selectOne(new EntityWrapper<TeacherEntity>().eq("account", account));
        if(teacher==null || !passwordService.matches(password, teacher.getPassword())) {
            throw new ApiException(401, "账号或密码不正确");
        }
        if (passwordService.needsUpgrade(teacher.getPassword())) {
            teacher.setPassword(passwordService.encode(password));
            if (!teacherService.updateById(teacher)) {
                throw new ApiException(500, "登录凭证升级失败，请重试");
            }
        }
        String token = tokenService.generateToken(teacher.getId(), account,"teacher", "teacher" );
        return R.ok().put("token", token);
    }

    @PostMapping("/logout")
    public R logout(HttpServletRequest request) {
        tokenService.revokeToken(CurrentUser.id(request), "teacher");
        return R.ok("退出成功");
    }

    /**
     * 获取用户的session用户信息
     */
    @RequestMapping("/session")
    public R getCurrUser(HttpServletRequest request){
        if (!"teacher".equals(CurrentUser.role(request)) && !CurrentUser.isAdmin(request)) {
            throw new ApiException(403, "无权访问该账户");
        }
        return R.ok().put("data", UserView.of(requireTeacher(CurrentUser.id(request))));
    }

    /**
     * 注册
     */
    @RequestMapping("/register")
    public R register(@Valid @RequestBody AccountDto.TeacherRegister request){
        if(teacherService.selectOne(new EntityWrapper<TeacherEntity>().eq("account", request.getAccount())) != null) {
            throw new ApiException(409, "注册用户已存在");
        }
        TeacherEntity teacherEntity = accountSupport.register(request);
        teacherEntity.setId(new Date().getTime());
        teacherEntity.setCreatedTime(new Date());
        teacherService.insert(teacherEntity);
        return R.ok();
    }


    /**
     * 修改
     */
    @RequestMapping("/update")
    public R update(@Valid @RequestBody AccountDto.TeacherUpdate requestBody, HttpServletRequest request){
        boolean admin = CurrentUser.isAdmin(request);
        Long id = admin && requestBody.getId() != null ? requestBody.getId() : CurrentUser.id(request);
        if (!admin && !"teacher".equals(CurrentUser.role(request))) {
            throw new ApiException(403, "无权修改该账户");
        }
        TeacherEntity teacherEntity = requireTeacher(id);
        accountSupport.update(teacherEntity, requestBody, admin);
        teacherService.updateById(teacherEntity);//全部更新
        return R.ok();
    }

    @RequestMapping("/page")
    public R page(@RequestParam Map<String, Object> params, TeacherEntity teacher, HttpServletRequest request){
        EntityWrapper<TeacherEntity> ew = new EntityWrapper<TeacherEntity>();
        Map<String, Object> safeParams = RequestQuery.sanitize(params, "userName", "account", "position", "phone");
        PageUtils page = teacherService.queryPage(safeParams, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, teacher), safeParams), safeParams));
        page.setList(page.getList().stream().map(item -> UserView.of((TeacherEntity)item)).collect(Collectors.toList()));
        return R.ok().put("data", page);
    }

    @RequestMapping("/delete")
    public R delete(@Valid @RequestBody ResourceRequest.Ids request){
        teacherService.deleteBatchIds(request.getIds());
        return R.ok();
    }

    @RequestMapping("/info/{id}")
    public R info(@PathVariable("id") Long id, HttpServletRequest request){
        ownershipService.requireAdmin(request);
        return R.ok().put("data", UserView.of(requireTeacher(id)));
    }

    /**
     * 后端保存
     */
    @RequestMapping("/save")
    public R save(@Valid @RequestBody AccountDto.TeacherRegister request){
        return register(request);
    }

    private TeacherEntity requireTeacher(Long id) {
        TeacherEntity teacher = teacherService.selectById(id);
        if (teacher == null) {
            throw new ApiException(404, "用户不存在");
        }
        return teacher;
    }
}

