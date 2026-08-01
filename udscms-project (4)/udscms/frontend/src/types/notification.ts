export interface NotificationItem {
  notificationId: string;
  userId: string;
  subject: string;
  message: string;
  readStatus: boolean;
  sentDate: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}
