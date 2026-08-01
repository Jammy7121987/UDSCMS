import { apiClient } from '@/services/apiClient';
import { NotificationItem, PageResponse } from '@/types/notification';

const BASE_PATH = '/notifications';

export function getNotifications(page = 0, size = 20) {
  return apiClient
    .get<PageResponse<NotificationItem>>(BASE_PATH, { params: { page, size } })
    .then((res) => res.data);
}

export function getUnreadCount() {
  return apiClient.get<number>(`${BASE_PATH}/unread-count`).then((res) => res.data);
}

export function markRead(id: string) {
  return apiClient.patch<void>(`${BASE_PATH}/${id}/read`);
}

export function deleteNotification(id: string) {
  return apiClient.delete<void>(`${BASE_PATH}/${id}`);
}

export const notificationService = {
  getNotifications,
  getUnreadCount,
  markRead,
  deleteNotification,
};

export default notificationService;
