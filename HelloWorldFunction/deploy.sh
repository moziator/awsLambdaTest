#!/usr/bin/env bash
set -euo pipefail

# deploy.sh
# Usage:
#   ./deploy.sh <function-name> [aws-profile] [region]
# Examples:
#   ./deploy.sh MyLambdaFunction           # uses default AWS profile and us-east-2
#   ./deploy.sh MyLambdaFunction myprofile us-east-2

FUNCTION_NAME="${1:-}"
AWS_PROFILE="${2:-default}"
REGION="${3:-us-east-2}"

if [ -z "$FUNCTION_NAME" ]; then
  echo "Usage: $0 <function-name> [aws-profile] [region]"
  exit 1
fi

echo "Building project..."
cd "$(dirname "$0")" || exit 2
mvn -DskipTests package

JAR=target/HelloWorld-1.0.jar
if [ ! -f "$JAR" ]; then
  echo "Expected $JAR to exist after build. Exiting." >&2
  exit 3
fi

echo "Updating Lambda function code for $FUNCTION_NAME (profile=$AWS_PROFILE region=$REGION) ..."

aws --profile "$AWS_PROFILE" --region "$REGION" lambda update-function-code \
  --function-name "$FUNCTION_NAME" \
  --zip-file "fileb://$JAR"

echo "Done. Uploaded $JAR to Lambda $FUNCTION_NAME in $REGION"
