import request from '@/utils/request'
import type { ApiResult, Profile } from '@/types'

export const fetchProfile = () =>
  request.get<unknown, ApiResult<Profile>>('/profile')