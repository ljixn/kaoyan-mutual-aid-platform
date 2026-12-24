package com.qing.dao;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface OwnedResourceDao {

    @Select("<script>SELECT COUNT(1) FROM ${tableName} WHERE id = #{id} AND ${ownerColumn} = #{ownerId}"
            + "<if test='roleColumn != null'> AND ${roleColumn} = #{ownerRole}</if></script>")
    long countOwned(@Param("tableName") String tableName, @Param("ownerColumn") String ownerColumn,
                    @Param("roleColumn") String roleColumn, @Param("id") Long id,
                    @Param("ownerId") Long ownerId, @Param("ownerRole") String ownerRole);

    @Update("<script>UPDATE ${tableName} SET status = #{status} WHERE id = #{id} AND ${ownerColumn} = #{ownerId}"
            + "<if test='roleColumn != null'> AND ${roleColumn} = #{ownerRole}</if></script>")
    int updateOwnedStatus(@Param("tableName") String tableName, @Param("ownerColumn") String ownerColumn,
                          @Param("roleColumn") String roleColumn, @Param("id") Long id,
                          @Param("ownerId") Long ownerId, @Param("ownerRole") String ownerRole,
                          @Param("status") String status);
}
