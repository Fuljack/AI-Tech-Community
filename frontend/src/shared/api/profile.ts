import request from '@/shared/utils/request'
import type { ApiResult, Profile } from '@/types'

export const fetchProfile = () =>
  request.get<unknown, ApiResult<Profile>>('/profile')

/**
 * 保存头像（PUT /api/admin/profile/avatar）。
 * 传 /uploads/yyyy/MM/x.png 相对路径、http(s) 外链，或空串清空头像。
 */
export async function updateProfileAvatar(avatar: string): Promise<ApiResult<Profile>> {
  const res = await request.put<unknown, ApiResult<Profile>>('/admin/profile/avatar', { avatar })
  if (res?.code !== 200) {
    throw new Error(res?.message || '保存头像失败')
  }
  return res
}