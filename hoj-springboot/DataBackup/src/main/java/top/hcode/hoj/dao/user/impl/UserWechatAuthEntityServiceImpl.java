package top.hcode.hoj.dao.user.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import top.hcode.hoj.dao.user.UserWechatAuthEntityService;
import top.hcode.hoj.mapper.UserWechatAuthMapper;
import top.hcode.hoj.pojo.entity.user.UserWechatAuth;

@Service
public class UserWechatAuthEntityServiceImpl extends ServiceImpl<UserWechatAuthMapper, UserWechatAuth>
        implements UserWechatAuthEntityService {
}
