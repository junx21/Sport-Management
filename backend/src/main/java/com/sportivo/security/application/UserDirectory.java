package com.sportivo.security.application;

import com.sportivo.security.persistence.AppUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Read access to users for the other modules (they never use the repository directly). */
@Service
@Transactional(readOnly = true)
public class UserDirectory {

    private final AppUserRepository users;

    public UserDirectory(AppUserRepository users) {
        this.users = users;
    }

    public List<UserView> findAll(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return users.findByIdIn(ids).stream().map(UserView::of).toList();
    }

    public Optional<UserView> findById(Long id) {
        return users.findById(id).map(UserView::of);
    }

    public Optional<UserView> findByEmail(String email) {
        return users.findByEmail(email).map(UserView::of);
    }
}
