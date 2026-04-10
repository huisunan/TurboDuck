package io.github.hsn.turboduck.flow.persistence.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("flow_draft")
public class FlowDraftEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long flowDefinitionId;

    private String definitionJson;

    private String checksum;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updatedAt;
}
