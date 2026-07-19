import { apiClient } from '@/services/apiClient';

export interface Notification {
  notificationId: string;
  title: string;
  message: string;
  sentDate: string;
  readStatus: boolean;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}

export function getNotifications(page = 0, size = 20) {
  return apiClient
    .get<PageResponse<Notification>>('/notifications', {
      params: { page, size }
    })
    .then(res => res.data);
}

export function getUnreadCount() {
  return apiClient
    .get<number>('/notifications/unread-count')
    .then(res => res.data);
}

export function markRead(id: string) {
  return apiClient.patch(`/notifications/${id}/read`);
}

export function deleteNotification(id: string) {
  return apiClient.delete(`/notifications/${id}`);
}

export const notificationService = {
  getNotifications,
  getUnreadCount,
  markRead,
  deleteNotification
};

export default notificationService;