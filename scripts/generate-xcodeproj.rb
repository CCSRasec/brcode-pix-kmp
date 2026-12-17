#!/usr/bin/env ruby
# Gera iosApp/iosApp.xcodeproj de forma reproduzível (gem xcodeproj, a mesma usada pelo CocoaPods).
# Uso: ruby scripts/generate-xcodeproj.rb
require 'fileutils'
require 'xcodeproj'

root = File.expand_path('..', __dir__)
ios_dir = File.join(root, 'iosApp')
project_path = File.join(ios_dir, 'iosApp.xcodeproj')
FileUtils.rm_rf(project_path)

project = Xcodeproj::Project.new(project_path)
target = project.new_target(:application, 'iosApp', :ios, '17.0')

group = project.main_group.new_group('iosApp', 'iosApp')
Dir.glob(File.join(ios_dir, 'iosApp', '*.swift')).sort.each do |file|
  target.add_file_references([group.new_reference(File.basename(file))])
end

gradle = target.new_shell_script_build_phase('Compile Kotlin framework')
gradle.shell_script = <<~'SH'
  if [ "YES" = "$OVERRIDE_KOTLIN_BUILD_IDE_SUPPORTED" ]; then
    echo "Pulando o Gradle: OVERRIDE_KOTLIN_BUILD_IDE_SUPPORTED=YES"
    exit 0
  fi
  if [ -z "$JAVA_HOME" ] && [ -d "/Applications/Android Studio.app/Contents/jbr/Contents/Home" ]; then
    export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
  fi
  cd "$SRCROOT/.."
  ./gradlew :shared:embedAndSignAppleFrameworkForXcode
SH
gradle.always_out_of_date = '1'
target.build_phases.delete(gradle)
target.build_phases.unshift(gradle)

target.build_configurations.each do |config|
  s = config.build_settings
  s['PRODUCT_NAME'] = 'BRCodeToolkit'
  s['PRODUCT_BUNDLE_IDENTIFIER'] = 'dev.ccsrasec.brcode'
  s['MARKETING_VERSION'] = '1.0.0'
  s['CURRENT_PROJECT_VERSION'] = '1'
  s['GENERATE_INFOPLIST_FILE'] = 'YES'
  s['INFOPLIST_KEY_CFBundleDisplayName'] = 'BR Code'
  s['INFOPLIST_KEY_UILaunchScreen_Generation'] = 'YES'
  s['INFOPLIST_KEY_UISupportedInterfaceOrientations'] = 'UIInterfaceOrientationPortrait'
  s['IPHONEOS_DEPLOYMENT_TARGET'] = '17.0'
  s['TARGETED_DEVICE_FAMILY'] = '1'
  s['SWIFT_VERSION'] = '6.0'
  s['SWIFT_TREAT_WARNINGS_AS_ERRORS'] = 'YES'
  s['CODE_SIGN_STYLE'] = 'Automatic'
  s['ENABLE_USER_SCRIPT_SANDBOXING'] = 'NO'
  s['FRAMEWORK_SEARCH_PATHS'] = ['$(inherited)', '$(SRCROOT)/../shared/build/xcode-frameworks/$(CONFIGURATION)/$(SDK_NAME)']
  s['OTHER_LDFLAGS'] = ['$(inherited)', '-framework', 'Shared', '-lsqlite3']
  # O shared publica só arm64 (aparelho e simulador em Apple Silicon).
  s['EXCLUDED_ARCHS[sdk=iphonesimulator*]'] = 'x86_64'
end

project.save

scheme = Xcodeproj::XCScheme.new
scheme.configure_with_targets(target, nil, launch_target: true)
scheme.save_as(project_path, 'iosApp', true)
puts "Gerado: #{project_path}"
