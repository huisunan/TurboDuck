package io.github.hsn.turboduck.flow.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.github.hsn.turboduck.flow.persistence.entity.FlowVersionEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * Flow 发布版本表访问接口。
 */
@Mapper
public interface FlowVersionMapper extends BaseMapper<FlowVersionEntity> {
}
