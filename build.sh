#!/bin/bash

# AI Developer Assistant - Build Script

set -e

echo "🔨 Building AI Developer Assistant..."
echo ""

# Clean and build
mvn clean package -DskipTests

echo ""
echo "✅ Build complete!"
echo ""
echo "📦 JAR location: target/ai-dev-assistant-1.0.0.jar"
echo ""
echo "To use the tool, add this alias to your ~/.bashrc or ~/.zshrc:"
echo ""
echo "  alias ai='java -jar $(pwd)/target/ai-dev-assistant-1.0.0.jar'"
echo ""
echo "Then run: source ~/.bashrc  (or ~/.zshrc)"
echo ""
echo "Test with: ai --help"
