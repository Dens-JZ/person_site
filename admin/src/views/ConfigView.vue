<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { api } from '@/api/client'
import { applyAdminBrand } from '@/stores/brand'

interface ConfigForm {
  logo_text: string
  logo_image: string
  avatar_image: string
  name: string
  motto: string
  typingText: string
  intro: string
  contact_email: string
  contact_phone: string
  contact_github: string
  contact_location: string
  qr_wechat: string
  qr_douyin: string
  qr_xiaohongshu: string
  beian: string
  beian_police: string
  copyright: string
}

const loading = ref(false)
const saving = ref(false)
const logoUploading = ref(false)
const avatarUploading = ref(false)
const qrUploading = ref<Record<string, boolean>>({})
const form = ref<ConfigForm>({
  logo_text: '',
  logo_image: '',
  avatar_image: '',
  name: '',
  motto: '',
  typingText: '',
  intro: '',
  contact_email: '',
  contact_phone: '',
  contact_github: '',
  contact_location: '',
  qr_wechat: '',
  qr_douyin: '',
  qr_xiaohongshu: '',
  beian: '',
  beian_police: '',
  copyright: '',
})

async function load() {
  loading.value = true
  try {
    const kv = await api.get<Record<string, string>>('/api/admin/site/config')
    let typing: string[] = []
    try {
      typing = JSON.parse(kv.typing ?? '[]')
    } catch {
      typing = []
    }
    form.value = {
      logo_text: kv.logo_text ?? '',
      logo_image: kv.logo_image ?? '',
      avatar_image: kv.avatar_image ?? '',
      name: kv.name ?? '',
      motto: kv.motto ?? '',
      typingText: typing.join('\n'),
      intro: kv.intro ?? '',
      contact_email: kv.contact_email ?? '',
      contact_phone: kv.contact_phone ?? '',
      contact_github: kv.contact_github ?? '',
      contact_location: kv.contact_location ?? '',
      qr_wechat: kv.qr_wechat ?? '',
      qr_douyin: kv.qr_douyin ?? '',
      qr_xiaohongshu: kv.qr_xiaohongshu ?? '',
      beian: kv.beian ?? '',
      beian_police: kv.beian_police ?? '',
      copyright: kv.copyright ?? '',
    }
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

onMounted(load)

/** 扫码联系二维码配置项 */
const QR_LIST = [
  { key: 'qr_wechat' as const, label: '微信' },
  { key: 'qr_douyin' as const, label: '抖音' },
  { key: 'qr_xiaohongshu' as const, label: '小红书' },
]

/** 上传 Logo / 头像图片 */
async function uploadImage(field: 'logo_image' | 'avatar_image', ev: Event) {
  const input = ev.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!/\.(png|jpe?g|webp|gif|svg|ico)$/i.test(file.name)) {
    ElMessage.warning('仅支持 PNG / JPG / WEBP / GIF / SVG / ICO 图片')
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.warning('图片不能超过 2MB')
    return
  }
  const busy = field === 'logo_image' ? logoUploading : avatarUploading
  busy.value = true
  try {
    const fd = new FormData()
    fd.append('file', file)
    const res = await api.postForm<{ url: string }>('/api/admin/upload', fd)
    form.value[field] = res.url
    ElMessage.success('图片已上传，点击「保存配置」后前台生效')
  } catch (e: any) {
    ElMessage.error(e.message ?? '上传失败')
  } finally {
    busy.value = false
  }
}

/** 上传扫码二维码图片 */
async function uploadQr(field: 'qr_wechat' | 'qr_douyin' | 'qr_xiaohongshu', ev: Event) {
  const input = ev.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!/\.(png|jpe?g|webp)$/i.test(file.name)) {
    ElMessage.warning('二维码请上传 PNG / JPG / WEBP 图片')
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.warning('图片不能超过 2MB')
    return
  }
  qrUploading.value[field] = true
  try {
    const fd = new FormData()
    fd.append('file', file)
    const res = await api.postForm<{ url: string }>('/api/admin/upload', fd)
    form.value[field] = res.url
    ElMessage.success('二维码已上传，点击「保存配置」后前台生效')
  } catch (e: any) {
    ElMessage.error(e.message ?? '上传失败')
  } finally {
    qrUploading.value[field] = false
  }
}

async function save() {
  if (!form.value.name.trim()) {
    ElMessage.warning('站点名称不能为空')
    return
  }
  const typing = form.value.typingText.split('\n').map((s) => s.trim()).filter(Boolean)
  if (!typing.length) {
    ElMessage.warning('至少填写一行打字机文案')
    return
  }
  saving.value = true
  try {
    await api.put('/api/admin/site/config', {
      logo_text: form.value.logo_text,
      logo_image: form.value.logo_image,
      avatar_image: form.value.avatar_image,
      name: form.value.name,
      motto: form.value.motto,
      typing: JSON.stringify(typing),
      intro: form.value.intro,
      contact_email: form.value.contact_email,
      contact_phone: form.value.contact_phone,
      contact_github: form.value.contact_github,
      contact_location: form.value.contact_location,
      qr_wechat: form.value.qr_wechat,
      qr_douyin: form.value.qr_douyin,
      qr_xiaohongshu: form.value.qr_xiaohongshu,
      beian: form.value.beian,
      beian_police: form.value.beian_police,
      copyright: form.value.copyright,
    })
    ElMessage.success('站点配置已保存，前台实时生效')
    applyAdminBrand({
      name: form.value.name,
      logoText: form.value.logo_text,
      logoImage: form.value.logo_image,
      avatarImage: form.value.avatar_image,
    })
  } catch (e: any) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="page-card" v-loading="loading" style="max-width: 860px">
    <h3 class="form-title">站点配置</h3>
    <el-form label-width="104px" label-position="left">
      <div class="upload-grid">
        <div class="fi-block">
          <label class="fi-label">站点 Logo 图片</label>
          <div class="upload-card">
            <div class="up-preview up-preview-logo">
              <img v-if="form.logo_image" :src="form.logo_image" alt="Logo" />
              <span v-else class="up-empty">{{ form.logo_text || 'D' }}</span>
            </div>
            <div class="up-meta">
              <p>显示于导航栏 / 页脚，建议 1:1 方形 PNG / SVG，≤ 2MB</p>
              <label class="up-btn" :class="{ busy: logoUploading }">
                {{ form.logo_image ? '更换图片' : '上传图片' }}
                <input type="file" accept="image/*" hidden :disabled="logoUploading" @change="uploadImage('logo_image', $event)" />
              </label>
              <el-button v-if="form.logo_image" size="small" text type="danger" @click="form.logo_image = ''">移除</el-button>
            </div>
          </div>
          <p class="tip">移除并保存后，前台回退显示「Logo 文字」圆徽章</p>
        </div>

        <div class="fi-block">
          <label class="fi-label">个人头像</label>
          <div class="upload-card">
            <div class="up-preview up-preview-avatar">
              <img v-if="form.avatar_image" :src="form.avatar_image" alt="头像" />
              <span v-else class="up-empty">{{ form.logo_text || 'D' }}</span>
            </div>
            <div class="up-meta">
              <p>显示于首页 Hero 区大头像，建议 1:1 方形 JPG / PNG，≤ 2MB</p>
              <label class="up-btn" :class="{ busy: avatarUploading }">
                {{ form.avatar_image ? '更换图片' : '上传图片' }}
                <input type="file" accept="image/*" hidden :disabled="avatarUploading" @change="uploadImage('avatar_image', $event)" />
              </label>
              <el-button v-if="form.avatar_image" size="small" text type="danger" @click="form.avatar_image = ''">移除</el-button>
            </div>
          </div>
          <p class="tip">移除并保存后，Hero 回退显示文字圆徽章</p>
        </div>
      </div>

      <div class="form-row">
        <el-form-item label="Logo 文字">
          <el-input v-model="form.logo_text" maxlength="2" style="width: 90px" />
          <span class="tip">未上传「站点 Logo 图片」时，前台导航栏 / 页脚用该文字作圆形徽章；同时是头像、文章作者头像的兜底文字</span>
        </el-form-item>
        <el-form-item label="站点名称" required>
          <el-input v-model="form.name" style="width: 220px" placeholder="示例开发者" />
        </el-form-item>
      </div>
      <el-form-item label="格言">
        <el-input v-model="form.motto" placeholder="勤思则得，善问则裕。" />
      </el-form-item>
      <el-form-item label="打字机文案" required>
        <el-input v-model="form.typingText" type="textarea" :rows="4" placeholder="每行一条，如：&#10;Java 后端工程师&#10;微服务开发工程师" />
        <span class="tip">每行一条，前台上轮换展示</span>
      </el-form-item>
      <el-form-item label="个人简介">
        <el-input v-model="form.intro" type="textarea" :rows="5" maxlength="600" show-word-limit />
      </el-form-item>
      <div class="form-row">
        <el-form-item label="联系邮箱">
          <el-input v-model="form.contact_email" style="width: 250px" />
        </el-form-item>
        <el-form-item label="联系电话">
          <el-input v-model="form.contact_phone" style="width: 200px" placeholder="13800000000" />
        </el-form-item>
        <el-form-item label="GitHub">
          <el-input v-model="form.contact_github" style="width: 200px" />
        </el-form-item>
      </div>
      <el-form-item label="所在城市">
        <el-input v-model="form.contact_location" style="width: 320px" />
      </el-form-item>

      <!-- 扫码联系二维码 -->
      <div class="qr-config">
        <label class="fi-label">扫码联系二维码（微信 / 抖音 / 小红书）</label>
        <div class="qr-config-grid">
          <div v-for="q in QR_LIST" :key="q.key" class="qr-card">
            <div class="qr-preview">
              <img v-if="form[q.key]" :src="form[q.key]" alt="二维码" />
              <span v-else class="qr-empty">待上传</span>
            </div>
            <div class="qr-meta">
              <strong>{{ q.label }}</strong>
              <div class="qr-ops">
                <label class="up-btn small" :class="{ busy: qrUploading[q.key] }">
                  {{ form[q.key] ? '更换' : '上传' }}
                  <input type="file" accept="image/*" hidden :disabled="qrUploading[q.key]" @change="uploadQr(q.key, $event)" />
                </label>
                <el-button v-if="form[q.key]" size="small" text type="danger" @click="form[q.key] = ''">移除</el-button>
              </div>
            </div>
          </div>
        </div>
        <p class="tip">建议 1:1 方形二维码图片（≤ 2MB）；前台「联系我」悬浮面板中点击可放大单独展示</p>
      </div>

      <div class="form-row">
        <el-form-item label="备案号">
          <el-input v-model="form.beian" style="width: 240px" placeholder="京ICP备xxxxxxxx号" />
        </el-form-item>
        <el-form-item label="公安备案号">
          <el-input v-model="form.beian_police" style="width: 260px" placeholder="京公网安备xxxxxxxxxxxxxx号" />
        </el-form-item>
        <el-form-item label="版权文案">
          <el-input v-model="form.copyright" style="width: 260px" placeholder="© 2020 - {year} Demo Developer ALL RIGHTS RESERVED" />
        </el-form-item>
      </div>
      <el-form-item>
        <el-button type="primary" size="large" :loading="saving" @click="save">保存配置</el-button>
      </el-form-item>
    </el-form>
  </div>
</template>

<style scoped>
.form-title {
  margin: 0 0 18px;
}

.form-row {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
}

.tip {
  color: #9ca3af;
  font-size: 12px;
  margin-top: 4px;
  display: block;
}

/* ===== Logo / 头像上传 ===== */
.upload-grid {
  display: flex;
  gap: 24px;
  flex-wrap: wrap;
  margin-bottom: 22px;
}

.fi-block {
  flex: 1;
  min-width: 340px;
}

.fi-label {
  display: block;
  font-size: 13px;
  color: #374151;
  margin-bottom: 8px;
  font-weight: 600;
}

.upload-card {
  display: flex;
  gap: 16px;
  align-items: center;
  border: 1px dashed #cbd5e1;
  border-radius: 12px;
  padding: 16px 18px;
  background: #fafbff;
}

.up-preview {
  flex-shrink: 0;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f1f5f9;
}

.up-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.up-preview-logo {
  width: 48px;
  height: 48px;
  border-radius: 10px;
  box-shadow: 0 3px 10px rgba(37, 99, 235, 0.3);
}

.up-preview-avatar {
  width: 88px;
  height: 88px;
  border-radius: 50%;
  box-shadow: 0 4px 16px rgba(124, 58, 237, 0.3);
}

.up-empty {
  color: #94a3b8;
  font-family: Georgia, serif;
  font-weight: 700;
}

.up-preview-logo .up-empty {
  font-size: 20px;
}

.up-preview-avatar .up-empty {
  font-size: 34px;
}

.up-meta p {
  font-size: 12px;
  color: #9ca3af;
  line-height: 1.6;
  margin: 0 0 10px;
}

.up-meta .up-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border: 1px solid var(--el-color-primary);
  color: var(--el-color-primary);
  border-radius: 6px;
  padding: 5px 12px;
  font-size: 12.5px;
  cursor: pointer;
  margin-right: 8px;
  transition: all 0.2s;
}

.up-meta .up-btn:hover,
.up-meta .up-btn.busy {
  background: var(--el-color-primary);
  color: #fff;
}

/* ===== 扫码二维码上传 ===== */
.qr-config {
  margin-bottom: 20px;
}

.qr-config-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
  margin-top: 8px;
}

.qr-card {
  border: 1px dashed #cbd5e1;
  border-radius: 12px;
  padding: 14px;
  background: #fafbff;
  display: flex;
  gap: 12px;
  align-items: center;
}

.qr-preview {
  width: 64px;
  height: 64px;
  border-radius: 10px;
  overflow: hidden;
  background: #f1f5f9;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.qr-preview img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.qr-empty {
  color: #cbd5e1;
  font-size: 11px;
}

.qr-meta strong {
  display: block;
  font-size: 13px;
  margin-bottom: 6px;
}

.qr-ops {
  display: flex;
  align-items: center;
  gap: 4px;
}

.up-btn.small {
  font-size: 11.5px;
  padding: 3px 10px;
}

@media (max-width: 900px) {
  .qr-config-grid {
    grid-template-columns: 1fr;
  }
}
</style>

