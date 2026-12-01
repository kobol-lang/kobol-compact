# Template for kobol-lang/homebrew-tap.
# The release workflow stamps PLACEHOLDER_VERSION and PLACEHOLDER_SHA256.
class Kobol17 < Formula
  desc "Kobol Compact CLI targeting Java 17 bytecode"
  homepage "https://github.com/kobol-lang/kobol-compact"
  version "PLACEHOLDER_VERSION"
  license "Apache-2.0 OR EPL-2.0"
  url "https://github.com/kobol-lang/kobol-compact/releases/download/v#{version}/kobol-17-#{version}.zip"
  sha256 "PLACEHOLDER_SHA256"

  depends_on "openjdk@17"

  def install
    libexec.install "lib/kobolc-17.jar"
    java = Formula["openjdk@17"].opt_bin/"java"

    (bin/"kobol-17").write <<~SH
      #!/bin/sh
      if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
        JAVA="$JAVA_HOME/bin/java"
      else
        JAVA="#{java}"
      fi
      exec "$JAVA" ${JAVA_OPTS:-} -jar "#{libexec}/kobolc-17.jar" "$@"
    SH
    chmod 0755, bin/"kobol-17"
  end

  def caveats
    <<~EOS
      kobol-17 emits Java 17 bytecode (major 61) and needs Java 17 or later.
      This formula supplies openjdk@17 unless JAVA_HOME points to another JDK.
      It installs alongside kobol and does not replace the Java 21 CLI.
    EOS
  end

  test do
    assert_match "Kobol compiler", shell_output("#{bin}/kobol-17 --version")

    (testpath/"hello.kbl").write <<~KOBOL
      PROGRAM HelloWorld
        VERSION "1.0"

        DATA:
          greeting : TEXT = "Hello, World!"

        PROCEDURE Main:
          DISPLAY greeting
          STOP RUN
        END-PROCEDURE
    KOBOL
    system bin/"kobol-17", "--check", "hello.kbl"
  end
end
