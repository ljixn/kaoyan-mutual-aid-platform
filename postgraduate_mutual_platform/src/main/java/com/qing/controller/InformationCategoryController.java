package com.qing.controller;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.qing.common.R;
import com.qing.entity.CategoryEntity;
import com.qing.entity.InformationCategoryEntity;
import com.qing.service.CategoryService;
import com.qing.service.InformationCategoryService;
import com.qing.utils.MPUtil;
import com.qing.utils.PageUtils;
import com.qing.dto.CategoryRequest;
import com.qing.dto.ResourceRequest;
import com.qing.security.ApiException;
import javax.validation.Valid;
import javax.validation.groups.Default;
import org.springframework.validation.annotation.Validated;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.Date;
import java.util.Map;


@RestController
@RequestMapping("/informationcategory")
public class InformationCategoryController {
    @Autowired
    private InformationCategoryService categoryService;

    /**
     * 后端列表
     */
    @RequestMapping("/page")
    public R page(@RequestParam Map<String, Object> params, InformationCategoryEntity category, HttpServletRequest request){
        EntityWrapper<InformationCategoryEntity> ew = new EntityWrapper<InformationCategoryEntity>();
		PageUtils page = categoryService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, category), params), params));
        return R.ok().put("data", page);
    }

	
    /**
     * 后端详情
     */
    @RequestMapping("/info/{id}")
    public R info(@PathVariable("id") String id){
        InformationCategoryEntity category = categoryService.selectById(id);
        return R.ok().put("data", category);
    }

    /**
     * 前端详情
     */
    @RequestMapping("/detail/{id}")
    public R detail(@PathVariable("id") String id){
        InformationCategoryEntity category = categoryService.selectById(id);
        return R.ok().put("data", category);
    }
    


    /**
     * 后端保存
     */
    @RequestMapping("/save")
    public R save(@Validated({CategoryRequest.Create.class, Default.class}) @RequestBody CategoryRequest requestBody){
        InformationCategoryEntity category = new InformationCategoryEntity();
        copy(requestBody, category);
    	category.setId(new Date().getTime()+new Double(Math.floor(Math.random()*1000)).longValue());
        category.setCreatedTime(new Date());
        categoryService.insert(category);
        return R.ok();
    }


    /**
     * 修改
     */
    @RequestMapping("/update")
    public R update(@Validated({CategoryRequest.Update.class, Default.class}) @RequestBody CategoryRequest requestBody){
        InformationCategoryEntity category = categoryService.selectById(requestBody.getId());
        if (category == null) throw new ApiException(404, "分类不存在");
        copy(requestBody, category);
        categoryService.updateById(category);//全部更新
        return R.ok();
    }
    

    /**
     * 删除
     */
    @RequestMapping("/delete")
    public R delete(@Valid @RequestBody ResourceRequest.Ids request){
        categoryService.deleteBatchIds(request.getIds());
        return R.ok();
    }

    private void copy(CategoryRequest source, InformationCategoryEntity target) {
        target.setCategoryName(source.getCategoryName());
        target.setDescription(source.getDescription());
        target.setStatus(source.getStatus());
    }


}
