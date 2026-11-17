/**
 * 基础设施域。
 *
 * <p>P1-⑤ 包结构按业务域垂直切分：本包为「基础设施域」的全部实现。
 * 与业务无关的技术设施：Spring/MyBatis/springdoc/CORS/静态资源等配置，
 * 以及加密、IP、JWT、Redis 等通用工具。
 * 注意：TestController 是契约测试用的探针接口，无业务语义，按「非业务支撑」归入本域 controller 子包。
 */
package com.fuljack.community.infra;
