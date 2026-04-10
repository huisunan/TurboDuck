package io.github.hsn.turboduck.flow.persistence.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.github.hsn.turboduck.flow.persistence.enums.RuntimeOperation;
import io.github.hsn.turboduck.flow.persistence.enums.RuntimeState;
import lombok.Data;

import java.util.Date;

@Data
@TableName("flow_runtime_record")
public class FlowRuntimeRecordEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long flowDefinitionId;

    private Long activeVersionId;

    private String registrationId;

    private RuntimeState runtimeState;

    private RuntimeOperation lastOperation;

    private String lastError;

    private Date startedAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updatedAt;
}
