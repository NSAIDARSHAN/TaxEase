package com.taxease.service;

import com.taxease.dto.response.NotificationResponse;
import com.taxease.security.UserPrincipal;

import java.util.List;

public interface NotificationService {

    List<NotificationResponse> getUserNotifications(UserPrincipal principal);

    void markAsRead(Long id, UserPrincipal principal);

    long getUnreadCount(UserPrincipal principal);
}
