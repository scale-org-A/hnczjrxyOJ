package top.hcode.hoj.pojo.dto;// com.example.yourproject.dto.BatchActivateUserDTO.java
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import java.util.List;

@Setter
@Getter
@Data
public class BatchActivateUserDTO {

    // Getters and Setters
    @NotEmpty(message = "用户ID列表不能为空")
    // UserInfo uses String uuid
    private List<String> userIds;

}