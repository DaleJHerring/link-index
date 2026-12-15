# link-index: cheapest reliable hosting + .com domain (checked Dec 15, 2026)

**Recommendation.** The **cheapest solid choice is Fly.io on its Free plan**: one always-on shared-cpu-1x machine with 512 MB and a 1 GB volume for the H2 file has a list price of $3.84/month. That fits inside the plan's $5 of included monthly usage, so the bill should be **$0/month** (a card is required). With a Cloudflare .com, **year one is about $11.17**. The **best AWS-learning choice is a Free-plan-eligible EC2 t3.micro** (deployed by hand or through Elastic Beanstalk) with H2 on EBS, Caddy for HTTPS and a Route 53 domain. That costs **$11.88/month** at list price, which new-account credits cover at first, so **year one is $22–$64.56** depending on whether Dale earns the second $100 of credits. For the **domain, use Cloudflare Registrar**: **$11.17** for the first year and the same at renewal. If you'd rather pay a price confirmed on the registrar's own site, Porkbun charges **$11.81** for both.

Prices are USD and taken from the pages listed under Sources. Where I calculated a monthly figure from an hourly or per-second rate, I used 730 hours per month and marked it *(calc)*. A figure I couldn't confirm on an official page is marked **(unconfirmed)**.

## Hosting

Sorted by what Dale would actually pay per month for one instance with at least 512 MB RAM, cheapest first. Rows at the same price keep the order shown.

| Option | Plan | Monthly cost (USD) | RAM | Sleeps when idle? | Database / disk | HTTPS + custom domain | Notes |
|---|---|---|---|---|---|---|---|
| **Fly.io** | Free plan: shared-cpu-1x (256 MB preset, $2.19) + 256 MB extra RAM at $6.00/GB + 1 GB volume at $0.15/GB | **$0 billed** while usage stays under the $5/mo included; list price $3.84 *(calc)*. The shared-cpu-2x 512 MB preset is $4.39 | 512 MB | No, as long as the machine isn't set to auto-stop | Volume $0.15/GB-mo (fits H2); first 10 GB of snapshots/mo free; Managed Postgres "Developer" $4/mo (256 MB, pauses when no client is connected) | Shared IPv4 + IPv6 free; dedicated IPv4 $2/mo. Custom domains are supported, but the pricing page doesn't list certificate prices | "Credit card required" for the $5/mo Free plan (new users get $1 starter credit without a card). Egress $0.02/GB (N. America/Europe). The memory price change took effect Oct 1, 2026 |
| Oracle Cloud | Always Free: Ampere A1 Flex VM | $0 | Up to 12 GB total (1,500 OCPU-hrs + 9,000 GB-hrs/mo ≈ 2 OCPU / 12 GB) | No, but idle VMs can be reclaimed (see Gotchas) | 200 GB block storage free (H2 works); Always Free Autonomous DB and MySQL HeatWave, but no free managed Postgres | DIY: run Caddy/Certbot for Let's Encrypt; any domain works | "Most users need a mobile phone number and a credit card." Home region only. 10 TB/mo egress free. Older guides say 4 OCPU / 24 GB; Oracle's page now says 2 / 12. You run the server yourself |
| Render | Free web service | $0 | 512 MB | **Yes**: spins down after 15 min without traffic; spin-up "takes about one minute" | **No persistent disk**. Free Postgres (1 GB) expires after 30 days, then 14-day grace | Custom domains + managed TLS supported | 750 free instance hours/mo. No card needed to start. Hobby workspace includes 5 GB bandwidth/mo, then $0.15/GB |
| Koyeb | Free instance | $0 | 512 MB, 0.1 vCPU | **Yes**: scales to zero after 1 hour without traffic | **No volumes** on Free. Free Postgres limited to 5 hours of active time and 1 GB | Automatic HTTPS. Custom domains: pricing page says 10 free, then $0.20/mo; the FAQ says 100 on Pro | Frankfurt or Washington, D.C. only. Card required, with a $29 pre-authorization hold. The pricing page now lists Pro ($29/mo) as the lowest plan, while the FAQ still describes a pay-as-you-go Starter plan, so the plans are unclear |
| Google Cloud Run | Request-based billing, min instances 0 | ~$0 within the free tier (180,000 vCPU-s, 360,000 GiB-s, 2M requests/mo). Keeping 1 instance warm (1 vCPU / 1 GiB at idle rates) is $13.14 before the free-tier discount *(calc)* | Configurable (use 1 GiB) | **Yes** with min 0 (JVM cold start); no with min instances = 1 | No persistent disk. Cloud SQL not priced here | HTTPS on run.app. Custom-domain mapping is "Preview", available in 10 regions only and "not recommended for production"; Google recommends a global load balancer (not priced) | The $300 / 90-day trial requires a card. Only 1 GB/mo of egress from North America is free. The Free Tier also includes one e2-micro VM + 30 GB disk (us-west1/us-central1/us-east1), a VM alternative I didn't price further |
| AWS Lambda + SnapStart (stretch) | Always-free tier | $0 at this traffic (1M requests + 400,000 GB-s/mo free); SnapStart has no extra charge on Java managed runtimes | Configurable | Doesn't sleep, but has cold starts; SnapStart shortens them | No local disk, so H2 is out. Aurora DSQL is always free (100k DPU + 1 GiB/mo); DynamoDB is another option | HTTPS function URL. A custom domain needs API Gateway or CloudFront (not priced) | Requires refactoring the Spring Boot app (e.g. aws-serverless-java-container) and storing sessions outside the JVM. **High exam value** (Lambda, API Gateway, DynamoDB) |
| Railway | Free | $0 (with $5/mo usage credit) | Max 0.5 GB/service | **Yes**: sleeps after 5–10 min without outbound traffic | 0.5 GB volume | **0 custom domains on Free** | No card. Not usable here because Free allows no custom domain |
| Azure App Service | F1 (Free), Linux | $0 | 1 GB; capped at 60 CPU-minutes/day | Not stated on the page | 1 GB storage | **"Free and shared service plans do not support SSL"**, so no HTTPS on a custom domain | Not usable here. The free plan is meant for trials and has no SLA |
| Koyeb | eco-micro | $2.68 | 512 MB, 0.25 vCPU | No | Volumes appear only under Pro ($29/mo) on the pricing page. Postgres: free 5 h, paid "Small" $29.76/mo | As for Koyeb Free | Cheap compute, but the H2 file has nowhere to persist without Pro or an external database |
| DigitalOcean App Platform | apps-s-1vcpu-0.5gb | $5.00 | 512 MiB | No | The pricing page lists no persistent local storage. Dev database $7/mo (512 MB); managed Postgres from $15/mo (1 GiB) | Not covered on the pricing page | 1 GiB container is $10 (fixed) or $12. 50 GiB bandwidth included, then $0.02/GiB |
| Railway | Hobby | ≈ $6 *(estimate)*: $5 plan includes $5 usage; 0.5 GB RAM alone is $5.00/mo at $10/GB-mo, plus light CPU ($20/vCPU-mo) and volume | Up to 48 GB | No (always on) | Volume $0.15/GB-mo, up to 5 GB (fits H2) | 2 custom domains per service with automatic Let's Encrypt certificates | Needs a post-paid card. Egress $0.05/GB |
| DigitalOcean Droplet | Basic 1 GiB / 1 vCPU | $6.00 | 1 GiB | No | 25 GiB SSD on the VM (H2 works); managed Postgres from $15/mo | DIY (Caddy/Certbot) | 1,000 GiB transfer included. Public IPv4 on new Droplets is "$0.00/hour" introductory, "subject to change". The $4 512 MiB Droplet is too small for a 512 MB JVM plus the OS |
| AWS Lightsail | Linux 1 GB (public IPv4) | $7 | 1 GB, 2 vCPU | No | 40 GB SSD (H2 works). Managed DB $15/mo (1 GB) | DIY HTTPS, or a Lightsail load balancer for $18/mo. **Static IP included** (free while attached) | 2 TB transfer included. The old 3-month free trial is gone, replaced by account credits. The $5 plan has only 0.5 GB (too tight); the IPv6-only 1 GB plan is $5 but needs an IPv4 front such as the Cloudflare proxy. Less exam-relevant than EC2 |
| Hetzner Cloud | CX23 (EU only) | $6.49 + IPv4 (€0.50, about $0.60) ≈ about $7.09 | 4 GB, 2 vCPU | No | 40 GB NVMe (H2 works) | DIY | Prices rose for new orders on Jun 15, 2026 (CX23 from $4.99 to $6.49). Available only in Nuremberg, Falkenstein and Helsinki. US locations now start at CPX11 for $20.49. Many plans showed "currently unavailable" when checked |
| Render | Paid instance (<1 CPU) + 1 GB disk | $7.25 ($7 + $0.25/GB disk) | 512 MB | No | Disk $0.25/GB-mo (H2 works); Postgres from $6/mo (256 MB) | 2 custom domains on Hobby (then $0.25/mo each) + automatic TLS | Zero server management. The next size up is $25 (2 GB). Bandwidth 5 GB/mo, then $0.15/GB |
| **AWS EC2** (± Elastic Beanstalk) | t3.micro, 8 GB gp3, public IPv4 | $11.88 *(calc)*: $0.0104/hr (= $7.59) + IPv4 $0.005/hr (= $3.65) + 8 GB × $0.08 | 1 GiB | No | EBS volume (H2 works on plain EC2; Beanstalk can replace instances, so pair it with RDS) | DIY with Caddy, or an ALB + free ACM certificate (ALB $0.0225/hr ≈ $16.43/mo *(calc)* + LCUs) | **Free-plan eligible**: t3.micro, t3.small, t4g.micro, t4g.small, c7i-flex.large, m7i-flex.large. Elastic Beanstalk itself costs nothing extra; AWS's page estimates "about $12/month" for one instance. The t4g.micro price wasn't shown on any page I could open. t4g.small is free for 750 h/mo only until Dec 31, 2026. **High exam value** |
| AWS ECS Fargate | 1 task, ARM, 0.25 vCPU / 1 GB | $8.51 compute *(calc)*; $12.16 with a public IPv4; ≈ $31–34 with an ALB | 1 GB | No | 20 GB ephemeral storage only; H2 would need EFS (not priced), so use RDS | Through an ALB + ACM | Rates: $0.03238/vCPU-hr and $0.00356/GB-hr (ARM, us-east-1). ECS Express Mode (AWS's App Runner replacement) also creates an ALB. Good exam value but over budget |
| Azure App Service | B1, Linux | $13.14 **(unconfirmed: third-party, East US)** | 1.75 GB | Not stated | 10 GB storage | SSL for custom domains is available on Basic and above | Azure's official price table didn't render ("$-"). The figure comes from a third-party guide checked Nov 2026 |
| AWS App Runner | — | **Not available**: closed to new customers | — | — | No persistent disk | Included | AWS's docs say App Runner "is no longer open to new customers" and recommend ECS Express Mode. For reference, list price is $0.007/GB-hr provisioned (1 GB ≈ $5.11/mo *(calc)*) + $0.064/vCPU-hr while active |

**Managed PostgreSQL, if Dale moves off H2:**
- **AWS Free plan:** covers RDS PostgreSQL on db.t3.micro / db.t4g.micro, paid from credits, for up to 6 months. After that the on-demand price applies, but AWS's price table didn't render, so it's **unconfirmed**.
- **Aurora:** Aurora PostgreSQL Serverless on the Free plan allows up to 4 ACU and 1 GiB storage. Aurora DSQL is always free up to 100k DPU and 1 GiB per month.
- **Other providers:** Fly MPG $4, Render $6, DigitalOcean dev DB $7 / managed $15, Lightsail $15, Koyeb $29.76.

**What a NEW AWS account gets (accounts created on or after Jul 15, 2025):**
- **Credits:** $100 in credits at sign-up, plus up to $100 more for finishing "Explore AWS" activities within 6 months.
- **Free plan length:** the Free plan lasts **6 months or until the credits run out, whichever comes first**. It can't be extended, and some services are restricted while on it.
- **When it ends:** the account is suspended unless it is upgraded to the Paid plan. Data is kept for 90 days, then deleted.
- **After upgrading:** leftover credits carry over to the Paid plan and expire 12 months after the account was created.
- **Payment method:** "not required for most new customers", but AWS may ask for one.
- **Always free:** Lambda (1M requests + 400,000 GB-s/mo), Aurora DSQL, and 100 GB/mo of data transfer out.

## Domain

| Registrar | .com first year | .com renewal | Notes (WHOIS privacy, DNS) |
|---|---|---|---|
| **Cloudflare Registrar** | $11.17 **(unconfirmed on Cloudflare's own site**: figure from Porkbun's comparison page, which sources tldes.com, checked Dec 15, 2026) | $11.17 (at cost; renews "only at the list price set by the registry") | No markup. Free WHOIS redaction by default (Porkbun notes that state/country still show). Free DNS and one-click DNSSEC. From prior knowledge, not re-checked: the domain must use Cloudflare's nameservers. Cloudflare shows prices only in its dashboard |
| Porkbun | $11.81 | $11.81 (transfer $11.81) | Free WHOIS privacy for as long as you hold the domain. No first-year sale on .com |
| Namecheap | $11.38 + $0.20 ICANN fee. New-customer promo $6.48 with code NEWCOM648 | $19.98 + $0.20 ICANN fee | Free WHOIS privacy (Withheld for Privacy). Free BasicDNS + DNSSEC when using Namecheap DNS. The renewal price is the catch |
| AWS Route 53 | $16.00 **(unconfirmed: third-party pages citing AWS's price list; AWS's PDF couldn't be opened)** | $16.00 (was $15 before Jul 1, 2026) | Hosted zone $0.50/mo + $0.40 per million queries; alias queries to AWS resources are free. Privacy protection included (per the third-party page). Good exam practice |

## What it costs in year one

| Setup | Hosting, 12 months | Domain + DNS | Year-one total |
|---|---|---|---|
| **Cheapest**: Fly.io Free plan (shared-cpu-1x 512 MB + 1 GB volume, H2) + Cloudflare .com | $0 billed, staying under the $5/mo usage allowance (list $46.08) | $11.17 (DNS free) | **$11.17** (worst case without the allowance: $57.25) |
| **AWS-learning**: EC2 t3.micro + 8 GB gp3 + public IPv4, H2 on EBS, Caddy, Route 53 domain + hosted zone | $142.56 list, minus credits: $42.56 out of pocket with $100 of credits, $0 with $200. Switch to the Paid plan before month 6 | $16 + $6 | **$22.00 – $64.56** |
| **Middle**: DigitalOcean 1 GiB Droplet (H2 on its SSD, Caddy) + Cloudflare .com | $72.00 | $11.17 | **$83.17** (managed alternative: Render $7.25/mo + disk = $98.17) |

## Gotchas

- **Sleeping free tiers break sign-in.** Render Free (15 min), Railway Free (5–10 min), Koyeb Free (1 h) and scale-to-zero Cloud Run all stop the JVM when idle. That drops in-memory `HttpSession`s, so users get logged out, and the next visitor waits for Spring Boot to boot (about a minute on Render). Either keep one instance always on, or store sessions outside the JVM (Spring Session JDBC) and use remember-me cookies.
- **The H2 file needs a persistent volume.** Render Free, Koyeb Free/Starter, Cloud Run, Lambda, DigitalOcean App Platform and plain Fargate lose local files on redeploy or restart. Elastic Beanstalk can replace instances. Use a Fly or Railway volume, a Render disk, or a VM disk, and run only one instance per H2 file. Take snapshots: Fly includes 10 GB/mo free, EBS snapshots cost $0.05/GB-mo.
- **Egress and small AWS line items add up.** Render Hobby includes only 5 GB/mo (then $0.15/GB), and Google gives 1 GB/mo free from North America. AWS gives 100 GB/mo free, but charges $0.005/hr for every public IPv4 ($3.65/mo) and about $16.43/mo plus LCUs for an ALB. Lightsail, DigitalOcean and Hetzner VMs include TBs of transfer.
- **Credits expire.** AWS's Free plan ends at 6 months or when credits run out. If Dale doesn't upgrade, the account is suspended and its data deleted after 90 days. Credits carried into the Paid plan expire at month 12. Google's $300 lasts 90 days and Oracle's $300 lasts 30. Render's free Postgres is deleted 30 days after creation (plus a 14-day grace period). The Fly allowance and Hetzner/Route 53 prices all changed in 2026, so recheck before committing.
- **Card requirements.** A card is required by Fly (for the $5 Free plan), Koyeb (with a $29 pre-authorization hold), Oracle (plus a phone number), Google Cloud and Railway Hobby. No card is needed to start on Render Free or Railway Free/Trial. AWS says a card is "not required for most new customers".
- **Oracle Always Free can reclaim a quiet VM.** Oracle can reclaim an instance if, over 7 days, its 95th-percentile CPU, network *and* memory (A1) are all under 20%. A low-traffic app on a 12 GB VM using about 1 GB qualifies, so size the VM small or expect to rebuild it.

## Sources

All pages were opened on **Dec 15, 2026**. Some fetches came back as stored copies dated Oct 26 – Dec 15, 2026: the Cloud Run and Azure pages were cached on Oct 26, 2026, and the Hetzner price-adjustment page had no cache date.

**AWS**
- [AWS Free Tier FAQs](https://aws.amazon.com/free/free-tier-faqs/)
- [AWS Free Tier](https://aws.amazon.com/free)
- [AWS Free Tier: Compute](https://aws.amazon.com/free/compute)
- [EC2 Free Tier usage (eligible instance types)](https://docs.aws.amazon.com/AWSEC2/latest/UserGuide/ec2-free-tier-usage.html)
- [EC2 T3 instances (on-demand prices)](https://aws.amazon.com/ec2/instance-types/t3/)
- [EC2 T4g instances](https://aws.amazon.com/ec2/instance-types/t4/)
- [EC2 On-Demand pricing (100 GB free egress)](https://aws.amazon.com/ec2/pricing/on-demand/)
- [Amazon VPC pricing (public IPv4)](https://aws.amazon.com/en/vpc/pricing/)
- [Amazon EBS pricing](https://aws.amazon.com/ebs/pricing)
- [Elastic Beanstalk pricing](https://aws.amazon.com/elasticbeanstalk/pricing)
- [Lightsail pricing](https://aws.amazon.com/lightsail/pricing)
- [Lightsail billing FAQ (free trial, static IP)](https://docs.aws.amazon.com/lightsail/latest/userguide/amazon-lightsail-frequently-asked-questions-faq-billing-and-account-management.html)
- [App Runner pricing](https://aws.amazon.com/apprunner/pricing/)
- [App Runner availability change](https://docs.aws.amazon.com/ja_jp/apprunner/latest/dg/apprunner-availability-change.html)
- [Fargate pricing](https://aws.amazon.com/fargate/pricing/)
- [Elastic Load Balancing pricing](https://aws.amazon.com/elasticloadbalancing/pricing/?z=3)
- [Lambda pricing (incl. SnapStart)](https://aws.amazon.com/lambda/pricing/?loc=ft)
- [RDS free (Free plan, Aurora, DSQL)](https://aws.amazon.com/rds/free)
- [RDS for PostgreSQL pricing (table didn't render)](https://aws.amazon.com/rds/postgresql/pricing)
- [Route 53 pricing](https://aws.amazon.com/route53/pricing/)

**Other hosts**
- [Render pricing](https://render.com/pricing)
- [Render free tier docs](https://render.com/docs/free)
- [Railway plans (docs)](https://docs.railway.com/pricing/plans)
- [Railway pricing](https://railway.com/pricing.md)
- [Railway custom domains](https://docs.railway.com/networking/domains/working-with-domains)
- [Fly.io pricing (full)](https://fly.io/pricing?view=full)
- [Fly.io pricing (markdown)](https://fly.io/pricing.md)
- [Fly.io 2026 pricing update](https://fly.io/pricing-update/)
- [Koyeb pricing FAQ](https://www.koyeb.com/docs/faqs/pricing)
- [Koyeb instance types](https://koyeb.com/docs/reference/instances)
- [Koyeb pricing](https://www.koyeb.com/pricing)
- [Cloud Run pricing](https://cloud.google.com/run/pricing?authuser=5)
- [Google Cloud free features and trial](https://docs.cloud.google.com/free)
- [Cloud Run custom domains](https://docs.cloud.google.com/run/docs/mapping-custom-domains)
- [Azure App Service Linux pricing](https://azure.microsoft.com/en-us/pricing/details/app-service/linux/?v=17.23h)
- [Azure App Service Linux pricing (alt URL)](https://azure.microsoft.com/pricing/details/app-service/linux/)
- [DigitalOcean Droplet pricing](https://digitalocean.com/pricing/droplets)
- [DigitalOcean App Platform pricing](https://docs.digitalocean.com/products/app-platform/details/pricing)
- [DigitalOcean PostgreSQL pricing](https://docs.digitalocean.com/products/databases/postgresql/details/pricing/)
- [Hetzner cost-optimized cloud](https://www.hetzner.com/cloud/cost-optimized)
- [Hetzner price adjustment](https://docs.hetzner.com/general/infrastructure-and-availability/price-adjustment/)
- [Hetzner European cloud](https://www.hetzner.com/european-cloud)
- [Oracle Always Free resources](https://docs.oracle.com/en-us/iaas/Content/FreeTier/resourceref.htm)
- [Oracle Free Tier](https://docs.oracle.com/iaas/Content/FreeTier/freetier.htm)

**Domains**
- [Cloudflare: buy .com domains](https://www.cloudflare.com/application-services/products/registrar/buy-com-domains)
- [Cloudflare domains](https://cloudflare.com/domains)
- [Cloudflare Registrar docs](https://developers.cloudflare.com/registrar)
- [Porkbun .com cost calculator (incl. competitor prices)](https://porkbun.com/about/domain-cost-calculator/com)
- [Porkbun TLD pricing](https://porkbun.com/products/domains/tld_pricing)
- [Namecheap .com](https://namecheap.com/domains/registration/gtld/com/)

**Third-party pages, used only where official pages failed and flagged in the tables**
- [usage.ai: Azure App Service pricing](https://www.usage.ai/blogs/azure/app-service-pricing/)
- [Classmethod: Route 53 TLD price change 2026](https://dev.classmethod.jp/en/articles/route53-tld-pricing-change-2026/)
- [CostGoat: Route 53 domain prices](https://costgoat.com/pricing/route-53-domains)
