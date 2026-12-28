package top.hcode.hoj.pojo.dto;

import lombok.Data;
import lombok.experimental.Accessors;
import top.hcode.hoj.pojo.entity.problem.*;

import java.util.List;


/**
 * @Author: Himit_ZH
 * @Date: 2020/12/14 22:30
 * @Description:
 */
@Data
@Accessors(chain = true)
public class ProblemDTO {

    private Problem problem;

    private List<ProblemCase> samples;

    private Boolean isUploadTestCase;

    private String uploadTestcaseDir;

    private String judgeMode;

    private Boolean changeModeCode;

    private Boolean changeJudgeCaseMode;
    //语言
    private List<Language> languages;
    //标签
    private List<Tag> tags;
    //代码模板
    private List<CodeTemplate> codeTemplates;
    //答案
    private List<CodeAnswer> codeAnswers;

}