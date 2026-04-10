package io.github.hsn.turboduck.flow.persistence.repository;

import com.baomidou.mybatisplus.extension.repository.CrudRepository;
import io.github.hsn.turboduck.flow.persistence.entity.FlowRuntimeRecordEntity;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowRuntimeRecordMapper;
import org.springframework.stereotype.Service;

@Service
public class FlowRuntimeRecordRepository extends CrudRepository<FlowRuntimeRecordMapper, FlowRuntimeRecordEntity> {
}
