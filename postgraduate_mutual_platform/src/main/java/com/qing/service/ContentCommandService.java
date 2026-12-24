package com.qing.service;

import com.qing.dto.ContentRequest;
import com.qing.entity.*;
import com.qing.security.*;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;
import java.util.Date;

@Service
public class ContentCommandService {

    private final HtmlSanitizer sanitizer;
    private final OwnershipService ownershipService;
    private final CommodityService commodityService;
    private final MaterialService materialService;
    private final ExperienceService experienceService;

    public ContentCommandService(HtmlSanitizer sanitizer, OwnershipService ownershipService,
                                 CommodityService commodityService, MaterialService materialService,
                                 ExperienceService experienceService) {
        this.sanitizer = sanitizer;
        this.ownershipService = ownershipService;
        this.commodityService = commodityService;
        this.materialService = materialService;
        this.experienceService = experienceService;
    }

    public CommodityEntity createCommodity(ContentRequest.Commodity request, HttpServletRequest servletRequest) {
        CommodityEntity entity = new CommodityEntity();
        updateCommodity(entity, request, false);
        entity.setId(newId());
        entity.setCreatedBy(CurrentUser.id(servletRequest));
        entity.setOwnerRole(CurrentUser.role(servletRequest));
        entity.setStatus("未审核");
        entity.setDelFlag("1");
        entity.setCreatedTime(new Date());
        commodityService.insert(entity);
        return entity;
    }

    public CommodityEntity updateCommodity(ContentRequest.Commodity request, HttpServletRequest servletRequest) {
        CommodityEntity entity = requireCommodity(request.getId(), servletRequest);
        updateCommodity(entity, request, CurrentUser.isAdmin(servletRequest));
        commodityService.updateById(entity);
        return entity;
    }

    public MaterialEntity createMaterial(ContentRequest.Material request, HttpServletRequest servletRequest) {
        MaterialEntity entity = new MaterialEntity();
        updateMaterial(entity, request, false);
        entity.setId(newId());
        entity.setCreatedBy(CurrentUser.id(servletRequest));
        entity.setOwnerRole(CurrentUser.role(servletRequest));
        entity.setStatus("未审核");
        entity.setCreatedTime(new Date());
        entity.setDelFlag("1");
        entity.setDownNum("0");
        materialService.insert(entity);
        return entity;
    }

    public MaterialEntity updateMaterial(ContentRequest.Material request, HttpServletRequest servletRequest) {
        MaterialEntity entity = requireMaterial(request.getId(), servletRequest);
        updateMaterial(entity, request, CurrentUser.isAdmin(servletRequest));
        materialService.updateById(entity);
        return entity;
    }

    public ExperienceEntity createExperience(ContentRequest.Article request, HttpServletRequest servletRequest) {
        ExperienceEntity entity = new ExperienceEntity();
        updateExperience(entity, request, false);
        entity.setId(newId());
        entity.setCreatedBy(CurrentUser.id(servletRequest));
        entity.setOwnerRole(CurrentUser.role(servletRequest));
        entity.setStatus("未审核");
        entity.setCreatedTime(new Date());
        entity.setClickNum(0);
        entity.setStoreNum(0);
        experienceService.insert(entity);
        return entity;
    }

    public ExperienceEntity updateExperience(ContentRequest.Article request, HttpServletRequest servletRequest) {
        ExperienceEntity entity = requireExperience(request.getId(), servletRequest);
        updateExperience(entity, request, CurrentUser.isAdmin(servletRequest));
        experienceService.updateById(entity);
        return entity;
    }

    public CommodityEntity changeCommodityStatus(Long id, String status, HttpServletRequest request) {
        CommodityEntity entity = requireCommodity(id, request);
        entity.setStatus(status);
        if (CurrentUser.isAdmin(request)) {
            commodityService.updateById(entity);
        } else {
            ownershipService.updateOwnedStatus("commodity", id, status, request);
        }
        return entity;
    }

    public MaterialEntity changeMaterialStatus(Long id, String status, HttpServletRequest request) {
        MaterialEntity entity = requireMaterial(id, request);
        entity.setStatus(status);
        if (CurrentUser.isAdmin(request)) {
            materialService.updateById(entity);
        } else {
            ownershipService.updateOwnedStatus("material", id, status, request);
        }
        return entity;
    }

    public void requireMaterialOwner(Long id, HttpServletRequest request) {
        requireMaterial(id, request);
    }

    public void requireExperienceOwners(Iterable<Long> ids, HttpServletRequest request) {
        java.util.List<Long> result = new java.util.ArrayList<>();
        ids.forEach(result::add);
        ownershipService.requireOwned("experience", result, request);
    }

    public CommodityEntity requireCommodity(Long id, HttpServletRequest request) {
        ownershipService.requireOwned("commodity", id, request);
        CommodityEntity entity = commodityService.selectById(id);
        if (entity == null) throw new ApiException(404, "商品不存在");
        return entity;
    }

    public MaterialEntity requireMaterial(Long id, HttpServletRequest request) {
        ownershipService.requireOwned("material", id, request);
        MaterialEntity entity = materialService.selectById(id);
        if (entity == null) throw new ApiException(404, "资料不存在");
        return entity;
    }

    public ExperienceEntity requireExperience(Long id, HttpServletRequest request) {
        ownershipService.requireOwned("experience", id, request);
        ExperienceEntity entity = experienceService.selectById(id);
        if (entity == null) throw new ApiException(404, "经验分享不存在");
        return entity;
    }

    private void updateCommodity(CommodityEntity entity, ContentRequest.Commodity request, boolean admin) {
        entity.setName(sanitizer.plainText(request.getName()));
        entity.setCategoryName(request.getCategoryName());
        entity.setPicture(request.getPicture());
        entity.setPrice(request.getPrice());
        entity.setStock(request.getStock());
        entity.setIntroduction(sanitizer.richText(request.getIntroduction()));
        if (admin) {
            entity.setStatus(request.getStatus());
            entity.setResult(sanitizer.richText(request.getResult()));
        } else if (entity.getId() != null) {
            entity.setStatus("未审核");
        }
    }

    private void updateMaterial(MaterialEntity entity, ContentRequest.Material request, boolean admin) {
        entity.setTitle(sanitizer.plainText(request.getTitle()));
        entity.setCategoryName(request.getCategoryName());
        entity.setPicture(request.getPicture());
        entity.setContent(sanitizer.richText(request.getContent()));
        entity.setIntroduction(sanitizer.richText(request.getIntroduction()));
        entity.setPrice(request.getPrice());
        entity.setStock(request.getStock());
        if (admin) {
            entity.setStatus(request.getStatus());
            entity.setResult(sanitizer.richText(request.getResult()));
        } else if (entity.getId() != null) {
            entity.setStatus("未审核");
        }
    }

    private void updateExperience(ExperienceEntity entity, ContentRequest.Article request, boolean admin) {
        entity.setTitle(sanitizer.plainText(request.getTitle()));
        entity.setCategoryName(request.getCategoryName());
        entity.setPicture(request.getPicture());
        entity.setContent(sanitizer.richText(request.getContent()));
        if (admin) {
            entity.setStatus(request.getStatus());
            entity.setResult(sanitizer.richText(request.getResult()));
            entity.setPublishTime(new Date());
        } else if (entity.getId() != null) {
            entity.setStatus("未审核");
        }
    }

    private Long newId() {
        return System.currentTimeMillis();
    }
}
