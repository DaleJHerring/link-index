#!/usr/bin/env bash
# Puts Link Index on AWS, or updates it. Made for AWS CloudShell, which has everything it needs:
#   ./deploy/deploy.sh                  first time: builds everything; later: ships the current code
#   ./deploy/deploy.sh --new-password   the same, and asks for a new owner password
# See docs/deploy-aws.md for costs, updates, backups and how to take it all down.
set -euo pipefail
cd "$(dirname "$0")/.."

stack=${LINK_INDEX_STACK:-link-index}
region=${AWS_REGION:-${AWS_DEFAULT_REGION:-us-east-1}}
export AWS_REGION=$region AWS_DEFAULT_REGION=$region AWS_PAGER=""
secret="/$stack/owner-password-hash"

say() { printf '\n==> %s\n' "$*"; }
die() { printf '\nStopped: %s\n' "$*" >&2; exit 1; }
output() {
  aws cloudformation describe-stacks --stack-name "$stack" \
    --query "Stacks[0].Outputs[?OutputKey=='$1'].OutputValue" --output text
}

new_password=no
case "${1:-}" in
  "") ;;
  --new-password) new_password=yes ;;
  *) die "unknown option $1" ;;
esac

aws sts get-caller-identity >/dev/null || die "not signed in to AWS. Open CloudShell in the AWS console and run this there."

say "Building the app and running its tests"
./mvnw -q -B clean package
jars=(target/link-index-*.jar)
jar=${jars[0]}
[ -s "$jar" ] || die "the build made no jar."

if [ "$new_password" = yes ] || ! aws ssm get-parameter --name "$secret" >/dev/null 2>&1; then
  say "Choose the owner password (12 characters or more). It isn't shown, and only its hash is stored."
  read -rsp "Owner password: " first; echo
  read -rsp "Same password again: " second; echo
  answer=$(printf '%s\n%s\n' "$first" "$second" | java -jar "$jar" --hash-password | tail -n 1)
  unset first second
  hash=${answer#LINKINDEX_OWNER_PASSWORD_HASH=}
  [ "$hash" != "$answer" ] || die "$answer"
  aws ssm put-parameter --name "$secret" --type SecureString --value "$hash" --overwrite >/dev/null
fi

say "Setting up AWS in $region (the first time takes several minutes)"
params=()
if ! aws cloudformation describe-stacks --stack-name "$stack" >/dev/null 2>&1; then
  ami=$(aws ssm get-parameter --query Parameter.Value --output text \
    --name /aws/service/ami-amazon-linux-latest/al2023-ami-kernel-default-x86_64)
  prefixes=$(aws ec2 describe-managed-prefix-lists --query 'PrefixLists[0].PrefixListId' --output text \
    --filters Name=prefix-list-name,Values=com.amazonaws.global.cloudfront.origin-facing)
  params=(--parameter-overrides "AmiId=$ami" "CloudFrontPrefixList=$prefixes")
fi
# parameters that aren't passed keep the values they were created with
aws cloudformation deploy --stack-name "$stack" --template-file deploy/link-index.yaml \
  --capabilities CAPABILITY_IAM --no-fail-on-empty-changeset ${params[@]+"${params[@]}"}

say "Uploading the app"
aws s3 cp --only-show-errors "$jar" "s3://$(output BucketName)/app/link-index.jar"

# A running server picks the new jar up on restart. A brand-new one isn't listening for commands yet,
# and fetches the jar by itself.
server=$(output ServerId)
if command=$(aws ssm send-command --instance-ids "$server" --document-name AWS-RunShellScript \
    --parameters 'commands=["systemctl restart link-index"]' --query Command.CommandId --output text 2>/dev/null); then
  aws ssm wait command-executed --command-id "$command" --instance-id "$server" || true
fi

url=$(output Url)
say "Waiting for the site to answer"
for _ in $(seq 60); do
  if curl -fsS -m 10 "$url/api/health" >/dev/null 2>&1; then
    printf '\nYour site is up: %s\nTo manage it, press Edit mode and sign in as "owner".\n' "$url"
    exit 0
  fi
  sleep 10
done
die "the server hasn't answered at $url after 10 minutes. docs/deploy-aws.md shows how to read its log."
