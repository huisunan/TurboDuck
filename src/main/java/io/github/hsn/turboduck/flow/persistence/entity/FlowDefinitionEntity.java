package io.github.hsn.turboduck.flow.persistence.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.github.hsn.turboduck.flow.persistence.enums.FlowStatus;
import io.github.hsn.turboduck.flow.persistence.enums.RuntimeState;
import lombok.Data;

import java.util.Date;

@Data
@TableName("flow_definition")
public class FlowDefinitionEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;

    private String name;

    private String description;

    private String sourceType;

    private FlowStatus status;

    private RuntimeState runtimeState;

    private Long currentPublishedVersionId;

    @TableField(fill = FieldFill.INSERT)
    private Date createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updatedAt;
}
