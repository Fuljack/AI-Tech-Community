<script setup lang="ts">
/**
 * 首页 HomeView（Task-B004 / F01）
 *  Section 节奏：Hero(深) → Skills(白) → Projects(浅灰) → Articles(白) → Messages(浅灰) → Contact(深)
 *  参考 UI_DESIGN.md § 页面结构。
 */
import { onMounted } from 'vue'
import Hero from '@/components/business/Hero.vue'
import SkillCloud from '@/components/business/SkillCloud.vue'
import ProjectCard from '@/components/business/ProjectCard.vue'
import ArticleCard from '@/components/business/ArticleCard.vue'
import SectionHeader from '@/components/business/SectionHeader.vue'
import MessageBoard from '@/components/business/MessageBoard.vue'
import { useHomeData } from '@/composables/useHomeData'

const { profile, projects, articles, loading, stacks, load } = useHomeData()
onMounted(load)
</script>

<template>
  <main class="bg-white text-slate-900">
    <!-- Hero · 深色 -->
    <Hero v-if="profile" :profile="profile" />
    <section v-else class="flex min-h-[50vh] items-center justify-center bg-slate-900 text-slate-400">
      Loading...
    </section>

    <!-- Section 01 · 技术能力（白色） -->
    <section id="skills" class="bg-white">
      <div class="mx-auto max-w-[1120px] px-6 py-24 sm:px-12 sm:py-32">
        <SectionHeader
          index="01."
          title="技术能力"
          caption="围绕 Vue3 全栈 + AI 应用这条主线，长期投入的技术方向。"
        />
        <SkillCloud
          v-if="!loading || profile"
          :stacks="stacks()"
        />
      </div>
    </section>

    <!-- Section 02 · 亮点项目（浅灰） -->
    <section id="projects" class="bg-slate-50">
      <div class="mx-auto max-w-[1120px] px-6 py-24 sm:px-12 sm:py-32">
        <SectionHeader
          index="02."
          title="亮点项目"
          caption="一些能完整讲清楚的、能上线 / 可演示的项目。"
        />
        <div
          v-if="projects.length"
          class="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3"
        >
          <ProjectCard
            v-for="p in projects"
            :key="p.id"
            :project="p"
          />
        </div>
        <p v-else class="text-slate-400">暂无项目。</p>
      </div>
    </section>

    <!-- Section 03 · 最新文章（白色） -->
    <section id="articles" class="bg-white">
      <div class="mx-auto max-w-[1120px] px-6 py-24 sm:px-12 sm:py-32">
        <SectionHeader
          index="03."
          title="最新文章"
          caption="记录项目经验、技术踩坑与产品思考。"
        />
        <div
          v-if="articles.length"
          class="grid grid-cols-1 gap-6 sm:grid-cols-2"
        >
          <RouterLink
            v-for="a in articles"
            :key="a.id"
            :to="`/blog/${a.slug || a.id}`"
            class="block focus:outline-none focus-visible:ring-2 focus-visible:ring-emerald-400 focus-visible:ring-offset-2"
          >
            <ArticleCard :article="a" />
          </RouterLink>
        </div>
        <p v-else class="text-slate-400">暂无文章。</p>

        <div v-if="articles.length" class="mt-8 text-right">
          <RouterLink to="/blog" class="text-sm text-emerald-600 hover:underline">
            查看全部文章 →
          </RouterLink>
        </div>
      </div>
    </section>

    <!-- Section 04 · 留言板（浅灰） -->
    <section id="messages" class="bg-slate-50">
      <div class="mx-auto max-w-[1120px] px-6 py-24 sm:px-12 sm:py-32">
        <SectionHeader
          index="04."
          title="留言板"
          caption="有任何想法、建议或合作意向，都可以直接留言，我会尽快回复。"
        />
        <MessageBoard target-type="home" />
      </div>
    </section>

    <!-- Section 05 · 联系方式 / CTA（深色） -->
    <section v-if="profile" id="contact" class="bg-slate-900 text-slate-200">
      <div class="mx-auto max-w-[1120px] px-6 py-24 text-center sm:px-12 sm:py-32">
        <p class="mb-3 text-sm font-semibold uppercase tracking-[0.18em] text-emerald-400">
          05.
        </p>
        <h2 class="text-3xl font-bold tracking-tight text-white sm:text-4xl">
          想聊聊？
        </h2>
        <p class="mx-auto mt-4 max-w-xl text-slate-400">
          欢迎通过下方方式联系，或者直接在站内留言。
        </p>

        <div class="mt-10 flex flex-wrap items-center justify-center gap-3">
          <a
            v-if="profile.email"
            :href="`mailto:${profile.email}`"
            class="inline-flex items-center rounded-md bg-emerald-500 px-5 py-3 text-sm font-semibold text-white transition hover:bg-emerald-600"
          >
            {{ profile.email }}
          </a>
          <a
            v-if="profile.github"
            :href="profile.github"
            target="_blank"
            rel="noreferrer"
            class="inline-flex items-center rounded-md border border-slate-600 px-5 py-3 text-sm font-semibold text-slate-200 transition hover:border-emerald-400 hover:text-emerald-400"
          >
            GitHub ↗
          </a>
        </div>
      </div>
    </section>

    <!-- Footer -->
    <footer class="bg-slate-900 text-slate-500">
      <div class="mx-auto max-w-[1120px] px-6 py-8 text-center text-xs sm:px-12">
        © {{ new Date().getFullYear() }} {{ profile?.name ?? '' }} · Built with Vue 3 + Vite
      </div>
    </footer>
  </main>
</template>