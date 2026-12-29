package org.alexandriebackendjava.service;

import java.util.List;
import java.util.Optional;

import org.alexandriebackendjava.entity.Session;

public interface SessionService {

    List<Session> getSessionsByUserId(Long userId);

    void deleteSession(Long sessionId, Long userId);
    void deleteOldSessions();
}