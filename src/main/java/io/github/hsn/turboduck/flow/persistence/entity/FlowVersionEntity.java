package io.github.hsn.turboduck.flow.persistence.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.github.hsn.turboduck.flow.persistence.enums.VersionState;
import lombok.Data;

import java.util.Date;

@Data
@TableName("flow_version")
public class FlowVersionEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long flowDefinitionId;

    private Integer version;

    private VersionState state;

    private String definitionJson;

    private String checksum;

    @TableField(fill = FieldFill.INSERT)
    private Date createdAt;

    private Date publishedAt;
}
