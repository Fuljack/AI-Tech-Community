/**
 * AI 能力域。
 *
 * <p>P1-⑤ 包结构按业务域垂直切分：本包为「AI 能力域」的全部实现。
 * AI 助手问答、检索增强（RAG）与 LLM 配置管理。
 * 含 llm 子包：大模型客户端、流式结果、提示词模板与异常定义，
 * 它们仅被本域使用，故随域内聚而非放入 infra。
 */
package com.fuljack.community.ai;
