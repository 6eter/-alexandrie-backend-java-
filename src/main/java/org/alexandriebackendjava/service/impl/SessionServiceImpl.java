package org.alexandriebackendjava.service.impl;

import lombok.RequiredArgsConstructor;
import org.alexandriebackendjava.entity.Session;
import org.alexandriebackendjava.repository.SessionRepository;
import org.alexandriebackendjava.service.SessionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

@RestController
@RequiredArgsConstructor
public class SessionServiceImpl implements SessionService {
    private final SessionRepository sessionRepository ;

    @Override
    public List<Session> getSessionsByUserId(Long userId) {

        return sessionRepository.findByUserId(userId);
    }

    @Override
    public void deleteSession(Long sessionId, Long userId) {
        sessionRepository.deleteByIdAndUserId(sessionId, userId) ;
    }



    @Override
    public void deleteOldSessions() {
        long currentTime = System.currentTimeMillis() ;
        sessionRepository.deleteByExpireTokenLessThan(currentTime);
    }
}
