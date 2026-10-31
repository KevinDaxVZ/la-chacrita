package pe.lachacrita.service;

import pe.lachacrita.dto.AuthDto.UserOut;
import pe.lachacrita.dto.AuthDto.UserUpdate;
import pe.lachacrita.model.User;

public interface AccountService {

    UserOut me(User user);

    UserOut update(User user, UserUpdate data);
}
