package io.github.hsn.turboduck.flow.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDefinitionEntity;
import org.apache.ibatis.annotations.Mapper;


/**
 * Flow 主定义表访问接口。
 */
@Mapper
public interface FlowDefinitionMapper extends BaseMapper<FlowDefinitionEntity> {
}
