package com.jasper.platform.config;

import com.jasper.platform.entity.NavCategory;
import com.jasper.platform.entity.Navigation;
import com.jasper.platform.entity.PublishStatus;
import com.jasper.platform.repository.NavCategoryRepository;
import com.jasper.platform.repository.NavigationRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Idempotent seed from docs/新闻媒体.md — creates fine-grained categories by name
 * without touching existing categories such as 常用 / 开发 / 学习.
 */
@Component
@Order(3)
public class MediaNavigationDataInitializer implements ApplicationRunner {

    private final NavCategoryRepository navCategoryRepository;
    private final NavigationRepository navigationRepository;

    public MediaNavigationDataInitializer(
            NavCategoryRepository navCategoryRepository,
            NavigationRepository navigationRepository
    ) {
        this.navCategoryRepository = navCategoryRepository;
        this.navigationRepository = navigationRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        // Sort starts at 10 so default demo categories (1–3) stay first.
        int sort = 10;

        seedCategory(sort++, "国际综合新闻", new Link[]{
                link("Reuters", "国际新闻，经济，金融，科技，公司", "https://www.reuters.com/"),
                link("Associated Press", "国际，美国，社会，突发新闻", "https://apnews.com/"),
                link("BBC", "国际新闻，政治，社会，文化", "https://www.bbc.com/"),
                link("The Guardian", "国际，社会，科技，文化", "https://www.theguardian.com/"),
                link("NPR", "美国及国际新闻，社会文化", "https://www.npr.org/"),
        });

        seedCategory(sort++, "财经商业", new Link[]{
                link("Financial Times", "全球金融，经济，商业", "https://www.ft.com/"),
                link("Bloomberg", "金融市场，公司，经济", "https://www.bloomberg.com/"),
                link("The Economist", "全球经济，政治，商业，科技分析", "https://www.economist.com/"),
                link("CNBC", "金融市场，公司，经济", "https://www.cnbc.com/"),
                link("Fortune", "企业，商业，科技", "https://fortune.com/"),
        });

        seedCategory(sort++, "科技新闻", new Link[]{
                link("MIT Technology Review", "AI，科技，科学，未来技术", "https://www.technologyreview.com/"),
                link("IEEE Spectrum", "工程，计算机，AI，芯片，机器人", "https://spectrum.ieee.org/"),
                link("Ars Technica", "计算机，Linux，硬件，软件，科学", "https://arstechnica.com/"),
                link("The Verge", "科技公司，AI，消费电子，互联网", "https://www.theverge.com/"),
                link("WIRED", "科技，互联网，AI，商业，文化", "https://www.wired.com/"),
                link("TechCrunch", "科技公司，创业，融资，AI", "https://techcrunch.com/"),
        });

        seedCategory(sort++, "开发者社区", new Link[]{
                link("Hacker News", "程序员，创业，AI，开源，技术讨论", "https://news.ycombinator.com/"),
                link("GitHub", "开源项目，代码，开发者社区", "https://github.com/"),
                link("Stack Overflow", "编程问题与解决方案", "https://stackoverflow.com/"),
                link("Reddit", "各领域社区讨论", "https://www.reddit.com/"),
                link("Lobsters", "程序员技术社区", "https://lobste.rs/"),
                link("DEV Community", "程序员文章，经验分享", "https://dev.to/"),
        });

        seedCategory(sort++, "AI 信息源", new Link[]{
                link("OpenAI", "AI，模型，研究，产品", "https://openai.com/"),
                link("Anthropic", "AI，Claude，AI Safety", "https://www.anthropic.com/"),
                link("Google DeepMind", "AI 研究", "https://deepmind.google/"),
                link("Meta AI", "AI 研究，开源模型", "https://ai.meta.com/"),
                link("Hugging Face", "AI 模型，数据集，社区", "https://huggingface.co/"),
                link("Papers with Code", "AI 论文 + 实现代码", "https://paperswithcode.com/"),
                link("arXiv", "AI / 计算机等领域论文预印本", "https://arxiv.org/"),
        });

        seedCategory(sort++, "技术文档", new Link[]{
                link("MDN", "Web，HTML，CSS，JavaScript", "https://developer.mozilla.org/"),
                link("Python Docs", "Python 官方文档", "https://docs.python.org/3/"),
                link("Git Docs", "Git 官方文档", "https://git-scm.com/doc"),
                link("Linux Kernel Docs", "Linux 内核文档", "https://docs.kernel.org/"),
                link("GNU", "GNU / Linux 相关", "https://www.gnu.org/"),
                link("Apache", "开源软件基金会", "https://www.apache.org/"),
                link("Spring", "Java / Spring", "https://spring.io/"),
                link("Vue", "Vue 官方文档", "https://vuejs.org/"),
                link("Docker", "Docker 官方", "https://www.docker.com/"),
                link("Kubernetes", "Kubernetes 官方", "https://kubernetes.io/"),
        });

        seedCategory(sort++, "科学学术", new Link[]{
                link("Nature", "顶级科学综合期刊", "https://www.nature.com/"),
                link("Science", "综合科学研究", "https://www.science.org/"),
                link("NASA", "航天，空间科学", "https://www.nasa.gov/"),
                link("CERN", "粒子物理", "https://home.cern/"),
                link("MIT", "大学，科研", "https://www.mit.edu/"),
                link("Stanford", "大学，科研", "https://www.stanford.edu/"),
        });

        seedCategory(sort++, "网络安全", new Link[]{
                link("Krebs on Security", "网络安全调查，事件", "https://krebsonsecurity.com/"),
                link("The Hacker News", "网络安全新闻", "https://thehackernews.com/"),
                link("BleepingComputer", "恶意软件，漏洞，Windows / Linux 安全", "https://www.bleepingcomputer.com/"),
                link("Dark Reading", "企业网络安全", "https://www.darkreading.com/"),
                link("OWASP", "Web 安全，漏洞，安全开发", "https://owasp.org/"),
        });

        seedCategory(sort++, "Crypto", new Link[]{
                link("CoinDesk", "Crypto 新闻，行业", "https://www.coindesk.com/"),
                link("The Block", "Crypto，研究，市场", "https://www.theblock.com/"),
                link("Cointelegraph", "Crypto 新闻", "https://cointelegraph.com/"),
                link("Decrypt", "Crypto，Web3", "https://decrypt.co/"),
                link("Ethereum", "Ethereum 官方", "https://ethereum.org/"),
                link("Bitcoin", "Bitcoin 资料", "https://bitcoin.org/"),
                link("Solana", "Solana 官方", "https://solana.com/"),
                link("DefiLlama", "DeFi 数据", "https://defillama.com/"),
                link("Dune", "链上数据分析", "https://dune.com/"),
        });

        seedCategory(sort++, "设计灵感", new Link[]{
                link("Awwwards", "高端网站，创意，交互，动画，个人站", "https://www.awwwards.com/"),
                link("Godly", "现代、实验性网页设计合集", "https://godly.website/"),
                link("Land-book", "Landing Page，SaaS，Startup，Portfolio", "https://land-book.com/"),
                link("One Page Love", "个人站 / 单页 / Portfolio", "https://onepagelove.com/"),
                link("Httpster", "极简，创意，艺术，实验性网页", "https://httpster.net/"),
                link("Mobbin", "Mobile / Web UI 模式参考", "https://mobbin.com/"),
        });

        seedCategory(sort++, "高质量图片", new Link[]{
                link("Unsplash", "高质量免费图片", "https://unsplash.com/"),
                link("Pexels", "图片与视频", "https://www.pexels.com/"),
                link("Pixabay", "视频，音乐，音效，插画", "https://pixabay.com/"),
        });

        seedCategory(sort++, "图标与 SVG", new Link[]{
                link("Lucide", "极简线性 SVG 图标库", "https://lucide.dev/"),
                link("Tabler Icons", "技术风格图标", "https://tabler.io/icons"),
                link("Phosphor Icons", "图标库", "https://phosphoricons.com/"),
                link("Heroicons", "Tailwind 团队图标", "https://heroicons.com/"),
                link("Iconify", "统一入口访问大量 Icon Set", "https://icon-sets.iconify.design/"),
                link("SVG Repo", "SVG 资源库：logo、icon、illustration", "https://www.svgrepo.com/"),
        });

        seedCategory(sort++, "插画", new Link[]{
                link("unDraw", "可改主题色的 SVG 插画", "https://undraw.co/"),
                link("Storyset", "Landing Page / 产品介绍插画", "https://storyset.com/"),
                link("IRA Design", "彩色 / 几何 / 现代插画", "https://iradesign.io/"),
        });

        seedCategory(sort++, "字体", new Link[]{
                link("Google Fonts", "免费字体资源", "https://fonts.google.com/"),
                link("Fontshare", "高质量免费字体", "https://www.fontshare.com/"),
                link("Font Squirrel", "免费可商用字体", "https://www.fontsquirrel.com/"),
        });

        seedCategory(sort++, "UI 组件", new Link[]{
                link("Figma Community", "UI Kit、Design System、模板", "https://www.figma.com/community/"),
                link("shadcn/ui", "现代简洁开发者风格 UI（React）", "https://ui.shadcn.com/"),
                link("Magic UI", "AI / SaaS Landing 动效组件", "https://magicui.design/"),
                link("Aceternity UI", "强视觉现代网页组件", "https://ui.aceternity.com/"),
        });

        seedCategory(sort++, "动画 Motion", new Link[]{
                link("LottieFiles", "Loading / 插画 / UI 动画", "https://lottiefiles.com/"),
                link("Rive", "交互式动画工具", "https://rive.app/"),
        });

        seedCategory(sort++, "3D / Web3D", new Link[]{
                link("Spline", "浏览器内 3D 设计", "https://spline.design/"),
                link("Poly Haven", "HDRI、贴图、3D 模型", "https://polyhaven.com/"),
        });

        seedCategory(sort++, "背景与视觉", new Link[]{
                link("SVG Backgrounds", "SVG 背景图案", "https://www.svgbackgrounds.com/"),
                link("Haikei", "Blob / Wave / Mesh 等 SVG 生成", "https://haikei.app/"),
                link("CSS Gradient", "CSS 渐变制作", "https://cssgradient.io/"),
                link("Coolors", "配色方案工具", "https://coolors.co/"),
        });

        seedCategory(sort++, "Mockup", new Link[]{
                link("LS Graphics", "设备与场景 Mockup", "https://www.ls.graphics/"),
                link("Mockup World", "免费 Mockup 资源", "https://www.mockupworld.co/"),
        });
    }

    private void seedCategory(int categorySort, String name, Link[] links) {
        NavCategory category = navCategoryRepository.findByName(name).orElseGet(() -> {
            NavCategory created = new NavCategory();
            created.setName(name);
            created.setSort(categorySort);
            created.setStatus(PublishStatus.ACTIVE);
            return navCategoryRepository.save(created);
        });

        int linkSort = 1;
        for (Link item : links) {
            if (navigationRepository.existsByCategory_IdAndUrl(category.getId(), item.url())) {
                linkSort++;
                continue;
            }
            Navigation navigation = new Navigation();
            navigation.setCategory(category);
            navigation.setName(item.name());
            navigation.setDescription(item.description());
            navigation.setUrl(item.url());
            navigation.setIcon(null);
            navigation.setSort(linkSort++);
            navigation.setStatus(PublishStatus.ACTIVE);
            navigationRepository.save(navigation);
        }
    }

    private static Link link(String name, String description, String url) {
        return new Link(name, description, url);
    }

    private record Link(String name, String description, String url) {
    }
}
