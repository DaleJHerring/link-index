# Put Link Index on AWS

One small server runs the app, CloudFront gives it a free `https://….cloudfront.net` address, and the database has its own disk with a copy saved every night. One command sets it all up. It has been checked with cfn-lint and shellcheck, but not yet run against a real AWS account.

## Go live

You need an AWS account. The whole job happens in the browser, in AWS CloudShell, which already has Java 21, Git and the AWS command line.

1. Sign in to the [AWS console](https://console.aws.amazon.com/) and pick **US East (N. Virginia)** at the top right.
2. Open **CloudShell** (the `>_` icon in the top bar).
3. Run:
   ```bash
   git clone https://github.com/DaleJHerring/link-index.git && cd link-index && ./deploy/deploy.sh
   ```
4. Choose the owner password when it asks: 12 characters or more. Only its hash is stored.
5. Wait for `Your site is up:` and open the address it prints. Press **Edit mode** and sign in as `owner`.

## What it costs

| Part | Price | Per month (730 hours) |
|---|---|---|
| t3.micro server | $0.0104/hour | $7.59 |
| Public IPv4 address | $0.005/hour | $3.65 |
| 12 GB of gp3 disk | $0.08/GB-month | $0.96 |
| CloudFront | 1 TB and 10 million requests a month always free | $0 |
| S3 (jar and backups) | pennies at this size | under $0.05 |
| **Total** | | **about $12.25** |

A new account gets $100 of credits at sign-up and can earn up to $100 more. The Free plan lasts 6 months or until the credits run out, and doesn't charge you unless you upgrade. At about $12.25 a month, six months uses about $74 of the first $100.

**Before the 6 months end**, upgrade to the Paid plan or save a copy of the database. AWS suspends a Free plan account when it ends, and erases it 90 days later.

AWS lists EC2 and S3 as available on the Free plan. It doesn't publish the full list of what the plan leaves out on the pages read here, so if a step is refused for that reason, the script stops with AWS's message.

Prices read December 23, 2026: [Free Tier](https://aws.amazon.com/free/), [Free Tier FAQs](https://aws.amazon.com/free/free-tier-faqs/), [Free Tier instance types](https://docs.aws.amazon.com/AWSEC2/latest/UserGuide/ec2-free-tier-usage.html), [T3 prices](https://aws.amazon.com/ec2/instance-types/t3/), [public IPv4](https://aws.amazon.com/vpc/pricing/), [EBS](https://aws.amazon.com/ebs/pricing) (its $0.08 is an example, not tied to a region), [CloudFront's free allowance](https://aws.amazon.com/free/networking/), [CloudShell](https://docs.aws.amazon.com/cloudshell/latest/userguide/vm-specs.html).

**Why not Lightsail?** Its 1 GB server is $7 a month with the address included, but https there needs a domain or an $18 load balancer. This setup has https without buying anything, and it uses EC2, IAM, S3, CloudFront, CloudFormation and Systems Manager, which the DVA-C03 study plan practices.

## Ship a new version

In CloudShell:

```bash
cd link-index && git pull && ./deploy/deploy.sh
```

It runs the tests first and stops if one fails. Add `--new-password` to change the owner password.

## Backups

At 09:00 UTC every night the app stops for a few seconds while the database is copied to the S3 bucket, under `backups/`. Copies are kept for 30 days. To put one back, open the server in **EC2 > Connect > Session Manager** and run, with your bucket's name and date:

```bash
sudo systemctl stop link-index
```

Then copy the file into **CloudShell** with `aws s3 cp s3://BUCKET/backups/linkindex-DATE.mv.db.gz .`, and put it back under `app/` as `restore.mv.db.gz` with `aws s3 cp linkindex-DATE.mv.db.gz s3://BUCKET/app/restore.mv.db.gz`: the server may read `app/` but not `backups/`. Back on the server:

```bash
sudo aws s3 cp s3://BUCKET/app/restore.mv.db.gz /tmp/restore.gz
sudo sh -c 'gunzip -c /tmp/restore.gz > /data/db/linkindex.mv.db && chown linkindex:linkindex /data/db/linkindex.mv.db'
sudo systemctl start link-index
```

## If something is wrong

Read the log from **Session Manager**: `sudo journalctl -u link-index -n 100`. For a server that never came up, `sudo cat /var/log/cloud-init-output.log`.

Right after setup the log repeats a failed start every 15 seconds until `deploy.sh` has uploaded the app. That is expected.

## What to know about it

- Only CloudFront's addresses can reach the server, and there is no SSH. The app trusts the visitor address in CloudFront's header for that reason, so don't open port 8080 to anyone else.
- Between CloudFront and the server, traffic is plain http, because a `cloudfront.net` address leaves the server without a certificate of its own. With your own domain, that leg can be encrypted too.
- The server keeps the Amazon Linux version it was made with. Every month or so, run `sudo dnf upgrade -y --releasever=latest && sudo reboot` in Session Manager.

## Take it all down

```bash
aws cloudformation delete-stack --stack-name link-index
```

This keeps a snapshot of the data disk and the S3 bucket, so nothing is lost by accident. Both cost a few cents a month until you delete them, along with the `/link-index/owner-password-hash` entry in Systems Manager's Parameter Store.
