package pe.lachacrita.service.impl;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.lachacrita.dao.FarmDao;
import pe.lachacrita.dao.UserDao;
import pe.lachacrita.dto.AuthDto.UserOut;
import pe.lachacrita.dto.AuthDto.UserUpdate;
import pe.lachacrita.model.Farm;
import pe.lachacrita.model.User;
import pe.lachacrita.service.AccountService;
import pe.lachacrita.support.SearchIndex;

@Service
public class AccountServiceImpl implements AccountService {

    private final UserDao users;
    private final FarmDao farms;

    public AccountServiceImpl(UserDao users, FarmDao farms) {
        this.users = users;
        this.farms = farms;
    }

    @Override
    @Transactional(readOnly = true)
    public UserOut me(User user) {
        String slug = farms.findByUserId(user.getId()).map(Farm::getSlug).orElse(null);
        return new UserOut(user.getId(), user.getPhone(), user.getFullName(), user.getEmail(), user.getRole(),
                user.getDistrict(), user.getLat(), user.getLng(), slug);
    }

    @Override
    @Transactional
    public UserOut update(User current, UserUpdate data) {
        User user = users.findById(current.getId()).orElseThrow();
        if (data.fullName() != null) {
            user.setFullName(StringUtils.normalizeSpace(data.fullName()));
            // El nombre del dueño también sirve para encontrar su chacra
            farms.findByUserId(user.getId()).ifPresent(f -> f.setSearchText(SearchIndex.of(f)));
        }
        if (data.email() != null) {
            user.setEmail(StringUtils.trimToNull(data.email()));
        }
        if (data.district() != null) {
            user.setDistrict(data.district());
        }
        if (data.lat() != null && data.lng() != null) {
            user.setLat(data.lat());
            user.setLng(data.lng());
        }
        return me(users.save(user));
    }
}
