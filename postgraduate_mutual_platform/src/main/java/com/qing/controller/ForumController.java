package com.qing.controller;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.qing.common.R;
import com.qing.entity.ForumEntity;
import com.qing.entity.StudentEntity;
import com.qing.entity.TeacherEntity;
import com.qing.entity.AdminEntity;
import com.qing.service.AdminService;
import com.qing.service.ForumService;
import com.qing.service.StudentService;
import com.qing.service.TeacherService;
import com.qing.utils.MPUtil;
import com.qing.utils.PageUtils;
import com.qing.dto.ContentRequest;
import com.qing.dto.ResourceRequest;
import com.qing.security.*;
import javax.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.*;

/**
 * @Author QingShuai
 * @Date 2023 04 29
 **/
@RestController
@RequestMapping("/forum")
@Slf4j
public class ForumController {

    @Autowired
    private ForumService forumService;

    @Autowired
    private StudentService studentService;

    @Autowired
    private TeacherService teacherService;

    @Autowired
    private AdminService adminService;

    @Autowired
    private OwnershipService ownershipService;

    @Autowired
    private HtmlSanitizer htmlSanitizer;

    /**
     * 前台论坛列表
     * @param params
     * @param forum
     * @param
     * @return
     */
    @RequestMapping("/flist")
    public R flist(@RequestParam Map<String, Object> params,ForumEntity forum){
        params = RequestQuery.sanitize(params, "title", "parentId", "createdBy", "createdTime", "add_time");
        EntityWrapper<ForumEntity> ew = new EntityWrapper<ForumEntity>();
        PageUtils page = forumService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.allEq(ew, forum), params), params));
        return R.ok().put("data", page);
    }

    /**
     * 前端论坛模糊查找
     * @param params
     * @param forum
     * @return
     */
    @RequestMapping("/searchList")
    public R searchList(@RequestParam Map<String, Object> params,ForumEntity forum){
        params = RequestQuery.sanitize(params, "title", "parentId", "createdBy", "createdTime", "add_time");
        EntityWrapper<ForumEntity> ew = new EntityWrapper<ForumEntity>();
        PageUtils page = forumService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, forum), params), params));
        return R.ok().put("data", page);
    }


    /**
     * 论坛详情
     */
    @RequestMapping("/list/{id}")
    public R list(@PathVariable("id") String id){
        ForumEntity forum = forumService.selectById(id);
        if (forum == null) {
            throw new ApiException(404, "帖子不存在");
        }
        forum.setContent(htmlSanitizer.richText(forum.getContent()));
        getChilds(forum);
        if(forum.getChilds()!=null){
            List<ForumEntity> childs = forum.getChilds();
            for(ForumEntity forumEntity : childs) {
                if(forumEntity.getUserName() != null && forumEntity.getUserName().contains("老师")){
                    TeacherEntity teacher = teacherService.selectById(forumEntity.getCreatedBy());
                    forumEntity.setAvatar(teacher == null ? null : teacher.getAvatar());
                }else{
                    StudentEntity student = studentService.selectById(forumEntity.getCreatedBy());
                    forumEntity.setAvatar(student == null ? null : student.getAvatar());
                }
            }
        }

        return R.ok().put("data", forum);
    }

    /**
     * 获取子评论
     * @param forum
     * @return
     */
    private ForumEntity getChilds(ForumEntity forum) {
        List<ForumEntity> childs = new ArrayList<ForumEntity>();
        childs = forumService.selectList(new EntityWrapper<ForumEntity>().eq("parent_id", forum.getId()));
        for (ForumEntity child : childs) {
            child.setContent(htmlSanitizer.richText(child.getContent()));
        }
        if(childs == null || childs.size()==0) {
            return null;
        }
        forum.setChilds(childs);
        return forum;
    }

    /**
     * 前端保存
     */
    @RequestMapping("/add")
    public R add(@Valid @RequestBody ContentRequest.Forum requestBody, HttpServletRequest request){
        ForumEntity forum = new ForumEntity();
        forum.setContent(htmlSanitizer.richText(requestBody.getContent()));
        forum.setParentId(requestBody.getParentId());
        forum.setTitle(requestBody.getTitle());
        forum.setId(new Date().getTime()+new Double(Math.floor(Math.random()*1000)).longValue());
        forum.setCreatedBy(CurrentUser.id(request));
        forum.setOwnerRole(CurrentUser.role(request));
        String sessionTable = CurrentUser.role(request);
        if(sessionTable.equals("student")){
            StudentEntity student = studentService.selectById(forum.getCreatedBy());
            forum.setUserName(student.getUserName());
        } else {
            TeacherEntity teacher = teacherService.selectById(forum.getCreatedBy());
            if (teacher == null) {
                AdminEntity admin = adminService.selectById(forum.getCreatedBy());
                if (admin == null) throw new ApiException(404, "用户不存在");
                forum.setUserName(admin.getUserName());
            } else {
                forum.setUserName(teacher.getUserName());
            }
        }
        if(forum.getParentId()!=null){
            EntityWrapper<ForumEntity> wrapper = new EntityWrapper<>();
            ForumEntity forumEntity = forumService.selectOne(wrapper.eq("id", forum.getParentId()));
            if (forumEntity == null) {
                throw new ApiException(404, "回复的帖子不存在");
            }
            forum.setTitle(forumEntity.getTitle());
        }
        forum.setCreatedTime(new Date());
        forum.setIsDone("开放");
        forum.setStatus("1");
        forum.setDel_flag("1");
        forumService.insert(forum);
        return R.ok();
    }

    /**
     * 发布
     * @param forum
     * @param request
     * @return
     */
    @RequestMapping("/publish")
    public R publish(@Valid @RequestBody ContentRequest.Forum requestBody, HttpServletRequest request){
        if (requestBody.getParentId() != null || requestBody.getTitle() == null || requestBody.getTitle().trim().isEmpty()) {
            throw new ApiException(400, "发布帖子需要标题，回复请使用回复接口");
        }
        return add(requestBody, request);
    }

    /**
     * 修改
     */
    @RequestMapping("/update")
    public R update(@Valid @RequestBody ContentRequest.Forum requestBody, HttpServletRequest request){
        ownershipService.requireOwned("forum", requestBody.getId(), request);
        ForumEntity forum = forumService.selectById(requestBody.getId());
        if (forum == null) throw new ApiException(404, "帖子不存在");
        forum.setContent(htmlSanitizer.richText(requestBody.getContent()));
        if (forum.getParentId() == null) {
            forum.setTitle(htmlSanitizer.plainText(requestBody.getTitle()));
        }
        forumService.updateById(forum);//全部更新
        return R.ok();
    }


    /**
     * 删除
     */
    @RequestMapping("/delete")
    public R delete(@Valid @RequestBody ResourceRequest.Ids requestBody, HttpServletRequest request){
        ownershipService.requireOwned("forum", requestBody.getIds(), request);
        forumService.deleteBatchIds(requestBody.getIds());
        return R.ok();
    }


    /**
     * 后台列表
     * @param params
     * @param forum
     * @param request
     * @return
     */
    @RequestMapping("/page")
    public R page(@RequestParam Map<String, Object> params,ForumEntity forum, HttpServletRequest request){
        params = RequestQuery.sanitize(params, "title", "parentId", "status", "createdTime", "add_time");
        if (!CurrentUser.isAdmin(request)) {
            forum.setCreatedBy(CurrentUser.id(request));
            forum.setOwnerRole(CurrentUser.role(request));
        }
        EntityWrapper<ForumEntity> ew = new EntityWrapper<ForumEntity>();
        PageUtils page = forumService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, forum), params), params));
        return R.ok().put("data", page);
    }

    /**
     * 后端列表
     */
    @RequestMapping("/list")
    public R list(@RequestParam Map<String, Object> params,ForumEntity forum, HttpServletRequest request){
        params = RequestQuery.sanitize(params, "title", "parentId", "status", "createdTime", "add_time");
        if(!CurrentUser.isAdmin(request)){
            forum.setCreatedBy(CurrentUser.id(request));
            forum.setOwnerRole(CurrentUser.role(request));
        }
        EntityWrapper<ForumEntity> ew = new EntityWrapper<ForumEntity>();
        PageUtils page = forumService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, forum), params), params));
        return R.ok().put("data", page);
    }

    /**
     * 后端详情
     */
    @RequestMapping("/info/{id}")
    public R info(@PathVariable("id") Long id, HttpServletRequest request){
        ownershipService.requireOwned("forum", id, request);
        ForumEntity forum = forumService.selectById(id);
        forum.setContent(htmlSanitizer.richText(forum.getContent()));
        return R.ok().put("data", forum);
    }

    /**
     * 后端保存
     */
    @RequestMapping("/save")
    public R save(@Valid @RequestBody ContentRequest.Forum requestBody, HttpServletRequest request){
        ForumEntity forum = new ForumEntity();
        forum.setContent(htmlSanitizer.richText(requestBody.getContent()));
        forum.setTitle(htmlSanitizer.plainText(requestBody.getTitle()));
        forum.setParentId(requestBody.getParentId());
        forum.setId(new Date().getTime()+new Double(Math.floor(Math.random()*1000)).longValue());
        forum.setCreatedTime(new Date());
        forum.setCreatedBy(CurrentUser.id(request));
        forum.setOwnerRole(CurrentUser.role(request));
        forum.setUserName(userName(forum.getCreatedBy(), request));
        if (forum.getStatus() == null) {
            forum.setStatus("1");
        }
        if (forum.getDel_flag() == null) {
            forum.setDel_flag("1");
        }
        if (forum.getIsDone() == null) {
            forum.setIsDone("开放");
        }
        forumService.insert(forum);
        return R.ok();
    }

    private String userName(Long id, HttpServletRequest request) {
        if ("student".equals(CurrentUser.role(request))) {
            StudentEntity student = studentService.selectById(id);
            if (student == null) throw new ApiException(404, "用户不存在");
            return student.getUserName();
        }
        TeacherEntity teacher = teacherService.selectById(id);
        if (teacher != null) return teacher.getUserName();
        AdminEntity admin = adminService.selectById(id);
        if (admin == null) throw new ApiException(404, "用户不存在");
        return admin.getUserName();
    }

}
