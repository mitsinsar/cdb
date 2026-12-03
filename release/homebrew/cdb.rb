class Cdb < Formula
  desc "Inspect and drive Compose Desktop apps from the command line"
  homepage "https://github.com/mitsinsar/cdb"
  url "https://github.com/mitsinsar/cdb/releases/download/v@VERSION@/cdb-@VERSION@.tar.gz"
  sha256 "@SHA256@"
  license "Apache-2.0"

  depends_on "openjdk@21"

  conflicts_with "tinycdb", because: "both install a `cdb` executable"

  def install
    libexec.install Dir["*"]
    (bin/"cdb").write_env_script libexec/"bin/cdb", Language::Java.overridable_java_home_env("21")
  end

  test do
    assert_match version.to_s, shell_output("#{bin}/cdb --version")
    ENV["CDB_HOME"] = testpath
    assert_match "No app", shell_output("#{bin}/cdb devices 2>&1", 3)
  end
end
