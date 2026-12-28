package top.hcode.hoj.dao.problem.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import top.hcode.hoj.dao.problem.CodeAnswerEntityService;
import top.hcode.hoj.mapper.CodeAnswerMapper;
import top.hcode.hoj.pojo.entity.problem.CodeAnswer;

/**
 * 题目答案
 */
@Service
public class CodeAnswerEntityServiceImpl   extends ServiceImpl<CodeAnswerMapper, CodeAnswer> implements CodeAnswerEntityService {
}
