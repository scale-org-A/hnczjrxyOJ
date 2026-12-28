package top.hcode.hoj.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.data.domain.Pageable;
import top.hcode.hoj.pojo.vo.ConfigurationVO;

import java.util.List;

/**
 * (Configuration)表数据库访问层
 *
 * @author guozhao
 * @since 2025-04-23 09:26:38
 */
public interface ConfigurationMapper extends BaseMapper<ConfigurationVO> {

    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    ConfigurationVO queryById(Integer id);

    /**
     * 通过code查询单条数据
     *
     * @param code
     * @return 实例对象
     */
    ConfigurationVO queryByCode(String code);

    /**
     * 查询指定行数据
     *
     * @param configurationVO 查询条件
     * @param pageable         分页对象
     * @return 对象列表
     */
    List<ConfigurationVO> queryAllByLimit(ConfigurationVO configurationVO, @Param("pageable") Pageable pageable);


    /**
     * 查询所有的
     */
    List<ConfigurationVO> queryAll(ConfigurationVO configurationVO);

    /**
     * 统计总行数
     *
     * @param configurationVO 查询条件
     * @return 总行数
     */
    long count(ConfigurationVO configurationVO);

    /**
     * 新增数据
     *
     * @param configurationVO 实例对象
     * @return 影响行数
     */
    int insert(ConfigurationVO configurationVO);

    /**
     * 批量新增数据（MyBatis原生foreach方法）
     *
     * @param entities List<Configuration> 实例对象列表
     * @return 影响行数
     */
    int insertBatch(@Param("entities") List<ConfigurationVO> entities);

    /**
     * 批量新增或按主键更新数据（MyBatis原生foreach方法）
     *
     * @param entities List<Configuration> 实例对象列表
     * @return 影响行数
     * @throws org.springframework.jdbc.BadSqlGrammarException 入参是空List的时候会抛SQL语句错误的异常，请自行校验入参
     */
    int insertOrUpdateBatch(@Param("entities") List<ConfigurationVO> entities);

    /**
     * 修改数据
     *
     * @param configurationVO 实例对象
     * @return 影响行数
     */
    int update(ConfigurationVO configurationVO);


    /**
     * 通过code修改数据
     *
     * @param configurationVO 实例对象
     * @return 影响行数
     */
    int updateByCode(ConfigurationVO configurationVO);

    /**
     * 通过主键删除数据
     *
     * @param id 主键
     * @return 影响行数
     */
    int deleteById(Integer id);

}

