import request from '@/shared/utils/request'
import type { ApiResult } from '@/types'

/**
 * 图片本地上传 / 媒体库 API 封装（对齐后端 AdminUploadController）。
 *
 *  - POST   /api/admin/upload/image  multipart/form-data，字段名 file
 *  - GET    /api/admin/upload/list   分页 + 子目录 + 关键词 + 递归
 *  - DELETE /api/admin/upload/file   ?path=/uploads/yyyy/MM/x.png（被引用时返回 409）
 *
 * 约定：返回的 path / url 一律是 `/uploads/yyyy/MM/{uuid}.{ext}` 相对路径，
 * 可直接写入 profile.avatar / project.cover / project.gallery / article.cover，
 * 也可直接作为 <img src>（生产由 Nginx location /uploads/ 直出，dev 由后端 / Vite 代理）。
 */

/** 上传成功后的返回值 */
export interface UploadImageData {
  /** 访问路径：/uploads/yyyy/MM/{uuid}.{ext} */
  url: string
  /** 服务端魔数识别出的真实类型：jpeg / png / gif / webp */
  detectedType: string
  /** 文件大小（字节） */
  size: number
}

/** 媒体库中的单个文件 */
export interface UploadFileItem {
  /** 文件名（含扩展名） */
  name: string
  /** 相对路径 + 访问 URL，如 /uploads/2026/11/xxx.png */
  path: string
  /** 所在子目录（相对 UPLOAD_DIR），根目录为空串 */
  dir: string
  size: number
  /** 人类可读大小，如 128.4 KB */
  sizeText: string
  /** yyyy-MM-dd HH:mm:ss */
  lastModified: string
}

/** 媒体库列表分页结果（后端直接返回 MyBatis-Plus IPage，字段为 records/total/current/size/pages） */
export interface UploadListData {
  records: UploadFileItem[]
  total: number
  current: number
  size: number
  pages?: number
}

export interface UploadListQuery {
  current?: number
  size?: number
  /** 子目录，如 2026/11；留空表示 UPLOAD_DIR 根 */
  dir?: string
  /** 文件名关键词（不区分大小写） */
  keyword?: string
  /** 是否递归子目录，默认 true（后端默认即递归） */
  recursive?: boolean
}

/** 业务失败（HTTP 200 + code!==200）统一转成 reject，避免调用方拿到空数据 */
function ensureOk<T>(res: ApiResult<T>): ApiResult<T> {
  if (res?.code !== 200) {
    throw new Error(res?.message || '请求失败')
  }
  return res
}

/** 上传单张图片（jpg/jpeg/png/webp/gif，单文件 ≤5MB） */
export async function uploadImage(file: File): Promise<ApiResult<UploadImageData>> {
  const fd = new FormData()
  fd.append('file', file)
  const res = await request.post<unknown, ApiResult<UploadImageData>>('/admin/upload/image', fd)
  return ensureOk(res)
}

/** 查询媒体库文件列表（按最后修改时间倒序） */
export async function fetchUploadFiles(
  params: UploadListQuery = {},
): Promise<ApiResult<UploadListData>> {
  const res = await request.get<unknown, ApiResult<UploadListData>>('/admin/upload/list', { params })
  return ensureOk(res)
}

/** 删除媒体库文件；文件仍被 avatar/cover/gallery 引用时后端返回 409 与中文提示 */
export async function deleteUploadFile(path: string): Promise<ApiResult<null>> {
  const res = await request.delete<unknown, ApiResult<null>>('/admin/upload/file', {
    params: { path },
  })
  return ensureOk(res)
}
