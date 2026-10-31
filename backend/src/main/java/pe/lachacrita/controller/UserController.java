package pe.lachacrita.controller;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.lachacrita.dto.AuthDto.UserOut;
import pe.lachacrita.dto.AuthDto.UserUpdate;
import pe.lachacrita.model.User;
import pe.lachacrita.security.CurrentUser;
import pe.lachacrita.service.AccountService;

@RestController
@RequestMapping("/users")
public class UserController {

    private final AccountService accounts;

    public UserController(AccountService accounts) {
        this.accounts = accounts;
    }

    @PatchMapping("/me")
    public UserOut update(@CurrentUser User user, @Valid @RequestBody UserUpdate data) {
        return accounts.update(user, data);
    }
}
