import { apiClient } from '@/services/apiClient';
import { PageResponse, ProgrammeRequest, ProgrammeResponse } from '@/types/administration';

const BASE_PATH = '/programmes';

export function listProgrammes() {
  return apiClient.get<ProgrammeResponse[]>(BASE_PATH).then((res) => res.data);
}

export function searchProgrammes(search: string | undefined, departmentId: string | undefined, page = 0, size = 20) {
  return apiClient
    .get<PageResponse<ProgrammeResponse>>(`${BASE_PATH}/search`, { params: { search, departmentId, page, size } })
    .then((res) => res.data);
}

export function getProgramme(id: string) {
  return apiClient.get<ProgrammeResponse>(`${BASE_PATH}/${id}`).then((res) => res.data);
}

export function createProgramme(request: ProgrammeRequest) {
  return apiClient.post<ProgrammeResponse>(BASE_PATH, request).then((res) => res.data);
}

export function updateProgramme(id: string, request: ProgrammeRequest) {
  return apiClient.put<ProgrammeResponse>(`${BASE_PATH}/${id}`, request).then((res) => res.data);
}

export function deactivateProgramme(id: string) {
  return apiClient.patch<void>(`${BASE_PATH}/${id}/deactivate`);
}

export const programmeService = {
  listProgrammes, searchProgrammes, getProgramme, createProgramme, updateProgramme, deactivateProgramme,
};
export default programmeService;
