package cn.djzhwq.site.config;

import cn.djzhwq.site.entity.CareerMap;
import cn.djzhwq.site.mapper.CareerMapMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 职业规划脑图数据自愈：
 * 1) 幂等建表（MySQL / H2 通用 DDL）；
 * 2) 表为空时自动写入两份默认示例脑图（前端工程师 / 英语进阶）。
 */
@Slf4j
@Order(70)
@Component
public class CareerMapInitializer implements CommandLineRunner {

    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS career_map (
                id          VARCHAR(64) PRIMARY KEY,
                name        VARCHAR(120) NOT NULL,
                icon        VARCHAR(32),
                accent      VARCHAR(24) DEFAULT '#2563eb',
                grand_badge TEXT,
                root_json   LONGTEXT,
                sort_order  INT DEFAULT 0,
                created_at  TIMESTAMP,
                updated_at  TIMESTAMP
            )
            """;

    private static final String CREATE_TABLE_H2 = """
            CREATE TABLE IF NOT EXISTS career_map (
                id          VARCHAR(64) PRIMARY KEY,
                name        VARCHAR(120) NOT NULL,
                icon        VARCHAR(32),
                accent      VARCHAR(24) DEFAULT '#2563eb',
                grand_badge TEXT,
                root_json   CLOB,
                sort_order  INT DEFAULT 0,
                created_at  TIMESTAMP,
                updated_at  TIMESTAMP
            )
            """;

    private final JdbcTemplate jdbcTemplate;
    private final CareerMapMapper careerMapMapper;

    public CareerMapInitializer(JdbcTemplate jdbcTemplate, CareerMapMapper careerMapMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.careerMapMapper = careerMapMapper;
    }

    @Override
    public void run(String... args) {
        try {
            jdbcTemplate.execute(CREATE_TABLE);
        } catch (Exception first) {
            try {
                jdbcTemplate.execute(CREATE_TABLE_H2);
            } catch (Exception e) {
                log.warn("[职业规划] 建表失败（后续查询可能不可用）：{}", e.getMessage());
                return;
            }
        }

        if (careerMapMapper.selectCount(null) > 0) {
            return;
        }

        CareerMap fe = new CareerMap();
        fe.setId("frontend");
        fe.setName("前端工程师");
        fe.setIcon("💻");
        fe.setAccent("#2563eb");
        fe.setSortOrder(1);
        fe.setGrandBadge("""
                {"title":"前端工程师大勋章","icon":"👑","rarity":"legend","desc":"点亮前端工程师脑图全部叶节点获得"}
                """.trim());
        fe.setRootJson("""
                {
                  "id":"fe-root","title":"前端工程师","icon":"💻",
                  "children":[
                    {
                      "id":"fe-base","title":"Web 基础","icon":"🧱","color":"#2563eb","badgeName":"基础筑基者","rarity":"bronze",
                      "desc":"构建页面结构、样式与交互的底层能力。",
                      "children":[
                        {"id":"fe-html","title":"HTML5 语义化","done":true,"completedAt":"2026-10-12","note":"已将个人站点首页结构改为语义化标签。","desc":"header/main/article/表单与无障碍。","tasks":[{"text":"掌握常用语义化标签","done":true},{"text":"完成响应式表单","done":true}]},
                        {"id":"fe-css","title":"CSS3 Flex / Grid","done":true,"completedAt":"2026-10-20","note":"熟练使用 CSS 变量搭建主题色系统。","desc":"现代布局、响应式与 CSS 变量。","tasks":[{"text":"掌握 Flex 与 Grid","done":true},{"text":"封装主题变量","done":true}]},
                        {"id":"fe-anim","title":"动效与过渡","done":true,"completedAt":"2026-11-02","desc":"transition / keyframes / 微交互。","tasks":[{"text":"实现卡片悬浮微交互","done":true}]}
                      ]
                    },
                    {
                      "id":"fe-lang","title":"核心语言","icon":"⚡","color":"#d97706","badgeName":"脚本掌控者","rarity":"silver",
                      "desc":"深入理解 JS 运行机制与 TS 类型系统。",
                      "children":[
                        {"id":"fe-js-core","title":"JS 核心与异步","done":true,"desc":"闭包、原型、EventLoop、Promise。","tasks":[{"text":"手写防抖节流与 Promise.all","done":true}]},
                        {"id":"fe-es6","title":"ES6+ 模块化","done":true,"desc":"解构、箭头函数、ESM 导入导出。","tasks":[{"text":"梳理 ESM 与 CJS 区别","done":true}]},
                        {"id":"fe-ts","title":"TypeScript 进阶","done":false,"desc":"泛型、接口、联合类型与工具类型。","tasks":[{"text":"给 API 层补全 TS 类型","done":true},{"text":"熟悉 Pick / Omit / Partial","done":false}]}
                      ]
                    },
                    {
                      "id":"fe-vue","title":"Vue 3 生态","icon":"💚","color":"#059669","badgeName":"组件工匠","rarity":"gold",
                      "desc":"你个人站点的主力前端技术栈。",
                      "children":[
                        {"id":"fe-comp","title":"组合式 API","done":true,"desc":"script setup / ref / watch / composable。","tasks":[{"text":"抽离 2 个自定义 composable","done":true}]},
                        {"id":"fe-router","title":"Vue Router 与守卫","done":false,"desc":"History/Hash 模式、动态路由与鉴权。","tasks":[{"text":"对比前台 History 与后台 Hash 路由","done":false}]},
                        {"id":"fe-ep","title":"Element Plus 实战","done":false,"desc":"表单校验、表格、弹窗与主题定制。","tasks":[{"text":"完成脑图交互组件","done":false}]}
                      ]
                    },
                    {
                      "id":"fe-eng","title":"工程化与部署","icon":"🛠️","color":"#7c3aed","badgeName":"工程领航员","rarity":"gold",
                      "desc":"从本地开发到线上稳定运行的完整闭环。",
                      "children":[
                        {"id":"fe-vite","title":"Vite 构建与代理","done":false,"desc":"开发反向代理、打包分块与环境变量。","tasks":[{"text":"分析 dist 产物体积","done":false}]},
                        {"id":"fe-nginx","title":"Nginx 与 HTTPS","done":false,"desc":"静态资源缓存、SPA 路由回退与证书部署。","tasks":[{"text":"配置 try_files 与 gzip","done":false}]},
                        {"id":"fe-perf","title":"性能优化复盘","done":false,"desc":"首屏加载、图片懒加载与 Lighthouse 90+。","tasks":[{"text":"输出一篇性能优化复盘","done":false}]}
                      ]
                    }
                  ]
                }
                """.trim());
        careerMapMapper.insert(fe);

        CareerMap en = new CareerMap();
        en.setId("english");
        en.setName("英语进阶");
        en.setIcon("🌍");
        en.setAccent("#059669");
        en.setSortOrder(2);
        en.setGrandBadge("""
                {"title":"双语探索者大勋章","icon":"🏅","rarity":"legend","desc":"完成英语进阶脑图全部子分支获得"}
                """.trim());
        en.setRootJson("""
                {
                  "id":"en-root","title":"英语进阶","icon":"🌍",
                  "children":[
                    {
                      "id":"en-vocab","title":"词汇积累","icon":"📖","color":"#059669","badgeName":"词汇拓荒者","rarity":"bronze",
                      "children":[
                        {"id":"en-v1","title":"高频 2000 词","done":true,"tasks":[{"text":"连续打卡 14 天","done":true}]},
                        {"id":"en-v2","title":"编程术语 300 词","done":true,"tasks":[{"text":"整理常见报错与 API 词汇","done":true}]}
                      ]
                    },
                    {
                      "id":"en-read","title":"阅读输入","icon":"📚","color":"#2563eb","badgeName":"原典阅读者","rarity":"silver",
                      "children":[
                        {"id":"en-r1","title":"三大从句与长难句","done":false,"tasks":[{"text":"精析 20 句官方文档","done":false}]},
                        {"id":"en-r2","title":"通读官方文档","done":false,"tasks":[{"text":"不依赖翻译读完 1 份指南","done":false}]}
                      ]
                    },
                    {
                      "id":"en-listen","title":"听力输入","icon":"🎧","color":"#7c3aed","badgeName":"顺耳听者","rarity":"silver",
                      "children":[
                        {"id":"en-l1","title":"英文技术播客","done":false,"tasks":[{"text":"精听 10 期播客","done":false}]},
                        {"id":"en-l2","title":"无字幕技术演讲","done":false,"tasks":[{"text":"看懂 2 个主题分享","done":false}]}
                      ]
                    },
                    {
                      "id":"en-out","title":"表达输出","icon":"🎙️","color":"#d97706","badgeName":"自信表达者","rarity":"gold",
                      "children":[
                        {"id":"en-o1","title":"英文 README 与 Commit","done":false,"tasks":[{"text":"给个人站点补英文简介","done":false}]},
                        {"id":"en-o2","title":"5 分钟口语自我介绍","done":false,"tasks":[{"text":"录制 3 次复述练习","done":false}]}
                      ]
                    }
                  ]
                }
                """.trim());
        careerMapMapper.insert(en);

        log.info("[职业规划] 已初始化 2 份默认示例脑图");
    }
}
