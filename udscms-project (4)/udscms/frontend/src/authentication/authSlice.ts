import { createSlice, PayloadAction } from '@reduxjs/toolkit';

export interface AuthUser {
  id: string;
  name: string;
  username: string;
  roles: string[];
}

interface AuthState {
  accessToken: string | null;
  refreshToken: string | null;
  user: AuthUser | null;
}

const persisted = sessionStorage.getItem('udscms.auth');
const initialState: AuthState = persisted
  ? JSON.parse(persisted)
  : { accessToken: null, refreshToken: null, user: null };

interface LoginResponsePayload {
  accessToken: string;
  refreshToken: string;
  user: AuthUser;
}

const authSlice = createSlice({
  name: 'auth',
  initialState,
  reducers: {
    setCredentials: (state, action: PayloadAction<LoginResponsePayload>) => {
      state.accessToken = action.payload.accessToken;
      state.refreshToken = action.payload.refreshToken;
      state.user = action.payload.user;
      sessionStorage.setItem('udscms.auth', JSON.stringify(state));
    },
    logout: (state) => {
      state.accessToken = null;
      state.refreshToken = null;
      state.user = null;
      sessionStorage.removeItem('udscms.auth');
    },
  },
});

export const { setCredentials, logout } = authSlice.actions;
export default authSlice.reducer;
