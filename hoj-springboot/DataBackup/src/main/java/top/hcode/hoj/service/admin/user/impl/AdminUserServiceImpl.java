package top.hcode.hoj.service.admin.user.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.manager.admin.user.AdminUserManager;
import top.hcode.hoj.pojo.dto.AdminEditUserDTO;
import top.hcode.hoj.pojo.dto.ChangePasswordDTO;
import top.hcode.hoj.pojo.entity.user.UserInfo;
import top.hcode.hoj.pojo.vo.UserRolesVO;
import top.hcode.hoj.service.admin.user.AdminUserService;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @Author: Himit_ZH
 * @Date: 2022/3/9 21:34
 * @Description:
 */
@Service
@Slf4j
public class AdminUserServiceImpl implements AdminUserService {

    @Resource
    private AdminUserManager adminUserManager;

    // 已激活
    private static final int STATUS_ACTIVE = 0;
    // 未激活
    private static final int STATUS_INACTIVE = 1;

    @Override
    public CommonResult<IPage<UserRolesVO>> getUserList(Integer limit, Integer currentPage, Boolean onlyAdmin, String keyword) {
        return CommonResult.successResponse(adminUserManager.getUserList(limit, currentPage, onlyAdmin, keyword));
    }

    @Override
    public CommonResult<Void> editUser(AdminEditUserDTO adminEditUserDto) {
        try {
            adminUserManager.editUser(adminEditUserDto);
            return CommonResult.successResponse();
        } catch (StatusFailException e) {
            return CommonResult.errorResponse(e.getMessage());
        }
    }

    @Override
    public CommonResult<Void> deleteUser(List<String> deleteUserIdList) {
        try {
            adminUserManager.deleteUser(deleteUserIdList);
            return CommonResult.successResponse();
        } catch (StatusFailException e) {
            return CommonResult.errorResponse(e.getMessage());
        }
    }

    @Override
    public CommonResult<Void> insertBatchUser(List<List<String>> users) {
        try {
            adminUserManager.insertBatchUser(users);
            return CommonResult.successResponse();
        } catch (StatusFailException e) {
            return CommonResult.errorResponse(e.getMessage());
        }
    }

    @Override
    public CommonResult<Map<Object, Object>> generateUser(Map<String, Object> params) {
        try {
            return CommonResult.successResponse(adminUserManager.generateUser(params));
        } catch (StatusFailException e) {
            return CommonResult.errorResponse(e.getMessage());
        }
    }

    @Override
    public CommonResult<Void> adminResetPassword(ChangePasswordDTO changePasswordDTO) {
        try {
            adminUserManager.adminResetPassword(changePasswordDTO);
            return CommonResult.successResponse();
        } catch (StatusFailException e) {
            return CommonResult.errorResponse(e.getMessage());
        }
    }

        /**
     * 批量激活指定用户ID的用户。
     * 处理用户激活逻辑，包括参数校验、查找用户、处理无效ID、更新用户状态，并返回激活结果。
     *
     * @param userIds 用户ID列表，不能为空或空列表
     * @return CommonResult<Void> 激活结果，包含成功或错误信息
     *         - 成功时返回激活数量及未找到ID的提示
     *         - 失败时返回参数错误或操作失败原因
     */
    @Override
    @Transactional
    public CommonResult<Void> batchActivateUsers(List<String> userIds) throws Exception {
        // 校验用户ID列表是否为空，若为空返回错误响应
        if (userIds == null || userIds.isEmpty()) {
            return CommonResult.errorResponse("用户ID列表不能为空");
        }

        // 查询数据库中的用户信息，用于后续激活处理
        List<UserInfo> usersToUpdate = adminUserManager.selectBatchIds(userIds);
        if (usersToUpdate.isEmpty()) {
            return CommonResult.errorResponse("根据提供的ID未找到任何用户。");
        }

        // 计算未找到的用户ID并记录警告日志
        List<String> foundIds = new ArrayList<>();
        for(UserInfo u : usersToUpdate) {
            foundIds.add(u.getUuid());
        }
        List<String> notFoundIds = new ArrayList<>(userIds);
        notFoundIds.removeAll(foundIds);
        if (!notFoundIds.isEmpty()) {
            log.warn("批量激活用户：未找到以下用户ID：{}", notFoundIds);
        }

        // 遍历用户列表，激活处于非活动状态的用户，并统计激活数量
        int activatedCount = 0;
        boolean hasUpdates = false;
        for (UserInfo user : usersToUpdate) {
            if (user.getStatus() == STATUS_INACTIVE) {
                user.setStatus(STATUS_ACTIVE);
                adminUserManager.updateById(user);
                activatedCount++;
                hasUpdates = true;
            }
        }

        // 根据激活数量和更新状态构造不同的成功或错误响应
        if (activatedCount > 0) {
            log.info("成功激活 {} 个用户。", activatedCount);
            String message = "成功激活 " + activatedCount + " 个用户。";
            if(!notFoundIds.isEmpty()){
                message += " 未找到 " + notFoundIds.size() + " 个用户ID。";
            }
            return CommonResult.successResponse(null, message);
        } else if (!hasUpdates && !usersToUpdate.isEmpty()) {
            String message = "列表中没有用户需要激活（可能都已激活或提供的ID无效）。";
            if(!notFoundIds.isEmpty()){
                message += " 此外，未找到 " + notFoundIds.size() + " 个用户ID。";
            }
            return CommonResult.successResponse(null, message);
        } else {
            return CommonResult.errorResponse("未能激活任何用户或提供的ID均无效。");
        }
    }
}