#!/bin/bash
echo "==================================================="
echo "TMSLink Plugin - Quick Test"
echo "==================================================="
echo ""
echo "✅ Fixed: Kotlin K2 compatibility"
echo "✅ Fixed: Tool window configuration"
echo "✅ Fixed: Annotation errors"
echo ""
echo "Running plugin in test IDE..."
echo ""

cd /home/fecsx/Documents/Iskola/szakDogaV1/TMSLink
./gradlew clean runIde

