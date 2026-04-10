package io.github.hsn.turboduck.flow.persistence.repository;

import com.baomidou.mybatisplus.extension.repository.CrudRepository;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDraftEntity;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDraftMapper;
import org.springframework.stereotype.Service;

@Service
public class FlowDraftRepository extends CrudRepository<FlowDraftMapper, FlowDraftEntity> {
}
