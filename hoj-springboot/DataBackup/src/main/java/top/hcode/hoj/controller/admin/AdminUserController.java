package top.hcode.hoj.controller.admin;


import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.extern.slf4j.Slf4j;
import org.apache.shiro.authz.annotation.RequiresAuthentication;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.dao.user.SessionEntityService;
import top.hcode.hoj.pojo.dto.AdminEditUserDTO;
import top.hcode.hoj.pojo.dto.ChangePasswordDTO;
import top.hcode.hoj.pojo.entity.user.Session;
import top.hcode.hoj.pojo.vo.UserRolesVO;
import top.hcode.hoj.service.admin.user.AdminUserService;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;


/**
 * @Author: Himit_ZH
 * @Date: 2020/12/6 15:18
 * @Description:
 */
@RestController
@RequestMapping("/api/admin/user")
@Slf4j
public class AdminUserController {

    @Autowired
    private AdminUserService adminUserService;

    @Autowired
    private SessionEntityService sessionEntityService;

    @GetMapping("/get-user-list")
    @RequiresAuthentication
    @RequiresPermissions("user_admin")
    public CommonResult<IPage<UserRolesVO>> getUserList(@RequestParam(value = "limit", required = false) Integer limit,
                                                        @RequestParam(value = "currentPage", required = false) Integer currentPage,
                                                        @RequestParam(value = "onlyAdmin", defaultValue = "false") Boolean onlyAdmin,
                                                        @RequestParam(value = "keyword", required = false) String keyword) {
        return adminUserService.getUserList(limit, currentPage, onlyAdmin, keyword);
    }


    /**
     * 修改用户信息
     * todo 是否考虑只能超级管理员去修改用户信息
     * @param adminEditUserDto
     * @return
     */
    @PutMapping("/edit-user")
    @RequiresPermissions("user_admin")
    @RequiresAuthentication
    public CommonResult<Void> editUser(@Valid @RequestBody AdminEditUserDTO adminEditUserDto) {
        return adminUserService.editUser(adminEditUserDto);
    }

    @DeleteMapping("/delete-user")
    @RequiresPermissions("user_admin")
    @RequiresAuthentication
    public CommonResult<Void> deleteUser(@RequestBody Map<String, Object> params) {
        return adminUserService.deleteUser((List<String>) params.get("ids"));
    }

    /**
     * 批量激活用户
     * @return 操作结果
     */
    @PostMapping("/batch-activate")
    @RequiresAuthentication
    @RequiresPermissions("user_admin")
    public CommonResult<Void> batchActivateUsers(@RequestBody Map<String, Object> params) throws Exception {
        return adminUserService.batchActivateUsers((List<String>) params.get("ids"));
    }

    @PostMapping("/insert-batch-user")
    @RequiresPermissions("user_admin")
    @RequiresAuthentication
    public CommonResult<Void> insertBatchUser(@RequestBody Map<String, Object> params) {
        return adminUserService.insertBatchUser((List<List<String>>) params.get("users"));
    }

    @PostMapping("/generate-user")
    @RequiresPermissions("user_admin")
    @RequiresAuthentication
    public CommonResult<Map<Object, Object>> generateUser(@RequestBody Map<String, Object> params) {
        return adminUserService.generateUser(params);
    }

    /**
     * 获取登录日志信息
     */
    @RequestMapping(value = "/getSession", method = RequestMethod.GET)
    @RequiresAuthentication
    @RequiresPermissions("user_admin")
    public CommonResult<IPage<Session>> getSession(@RequestParam(value = "currentPage", required = false) Integer currentPage,
                                                   @RequestParam(value = "limit", required = false) Integer limit,
                                                   @RequestParam(value = "userName",required = false) String userName,
                                                   @RequestParam(value = "nickName",required = false) String nickName){
        return CommonResult.successResponse(sessionEntityService.getSessionList(currentPage, limit, userName, nickName));
    }

    /**
     * 管理员重置用户密码
     * @param changePasswordDTO 包含用户 ID 和新密码的 DTO
     * @return 操作结果
     */
    @PostMapping("/reset-user-password")
    @RequiresAuthentication
    @RequiresPermissions("user_admin")
    public CommonResult<Void> adminResetPassword(@RequestBody ChangePasswordDTO changePasswordDTO) {
        try {
            adminUserService.adminResetPassword(changePasswordDTO);
            return CommonResult.successResponse("密码重置成功");
        } catch (Exception e) {
            return CommonResult.errorResponse("密码重置失败");
        }
    }

    /**
     * 管理员一键重置用户密码
     * @param uid
     * @return
     */
    @PostMapping("/reset-user-password-with-one-click")
    // @RequiresAuthentication
    //@RequiresPermissions("user_admin")
    public CommonResult<Void> adminResetPasswordWithOneClick(@RequestParam("uid") String uid) {
        log.info("uid：{}",uid);
        ChangePasswordDTO changePasswordDTO = new ChangePasswordDTO();
        // 将前端uuid赋值给DTO的uuid
        changePasswordDTO.setUuid(uid);
        // 设置默认固定密码
        changePasswordDTO.setNewPassword("Abc#@123");
        try {
            adminUserService.adminResetPassword(changePasswordDTO);
            return CommonResult.successResponse("密码重置成功");
        } catch (Exception e) {
            return CommonResult.errorResponse("密码重置失败");
        }
    }

}