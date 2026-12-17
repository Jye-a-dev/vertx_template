import { spawnSync } from 'node:child_process';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';

const isWindows = process.platform === 'win32';
const projectRoot = process.cwd();
const mvnw = path.join(projectRoot, isWindows ? 'mvnw.cmd' : 'mvnw');

function getJavaMajorVersion(javaHome) {
  if (!javaHome) return 0;
  const javaBin = path.join(javaHome, 'bin', isWindows ? 'java.exe' : 'java');
  if (!fs.existsSync(javaBin)) return 0;
  const res = spawnSync(javaBin, ['-version'], { encoding: 'utf8' });
  const output = `${res.stdout || ''}\n${res.stderr || ''}`;
  const match = output.match(/version\s+"(\d+)(?:\.(\d+))?/);
  if (!match) return 0;
  const major = Number.parseInt(match[1], 10);
  return major === 1 ? Number.parseInt(match[2] || '0', 10) : major;
}

function resolveJava21Home() {
  if (getJavaMajorVersion(process.env.JAVA_HOME) >= 21) {
    return process.env.JAVA_HOME;
  }

  const candidateDirs = [];
  const home = os.homedir();
  const jdksDir = path.join(home, '.jdks');
  if (fs.existsSync(jdksDir)) {
    for (const entry of fs.readdirSync(jdksDir, { withFileTypes: true })) {
      if (entry.isDirectory()) {
        candidateDirs.push(path.join(jdksDir, entry.name));
      }
    }
  }

  if (isWindows) {
    for (const base of ['C:\\Program Files\\Java', 'C:\\Program Files\\Eclipse Adoptium', 'C:\\Program Files\\Microsoft']) {
      if (fs.existsSync(base)) {
        for (const entry of fs.readdirSync(base, { withFileTypes: true })) {
          if (entry.isDirectory()) {
            candidateDirs.push(path.join(base, entry.name));
          }
        }
      }
    }
  } else {
    for (const base of ['/usr/lib/jvm', '/Library/Java/JavaVirtualMachines']) {
      if (fs.existsSync(base)) {
        for (const entry of fs.readdirSync(base, { withFileTypes: true })) {
          if (entry.isDirectory()) {
            candidateDirs.push(path.join(base, entry.name));
            candidateDirs.push(path.join(base, entry.name, 'Contents', 'Home'));
          }
        }
      }
    }
  }

  for (const dir of candidateDirs) {
    if (getJavaMajorVersion(dir) >= 21) {
      return dir;
    }
  }

  return process.env.JAVA_HOME;
}

const CLI_BUILD_PROP = '-Doutput.build.dir=target-cli';

function runCommand(cmd, args, env) {
  const result = spawnSync(cmd, args, {
    stdio: 'inherit',
    env,
    shell: isWindows && cmd.endsWith('.cmd'),
  });
  process.exit(result.status ?? 1);
}

const javaHome = resolveJava21Home();
const env = { ...process.env };
if (javaHome) {
  env.JAVA_HOME = javaHome;
  const binDir = path.join(javaHome, 'bin');
  env.PATH = `${binDir}${path.delimiter}${env.PATH || ''}`;
}

const task = process.argv[2];

switch (task) {
  case 'dev':
    runCommand(
      mvnw,
      [CLI_BUILD_PROP, 'compile', 'exec:java', '-Dexec.mainClass=com.template.vertx.Application'],
      env,
    );
    break;
  case 'build':
    runCommand(mvnw, [CLI_BUILD_PROP, 'clean', 'package'], env);
    break;
  case 'start': {
    const fatJar = path.join(projectRoot, 'target-cli', 'vertx-template-fat.jar');
    if (!fs.existsSync(fatJar)) {
      console.error('Fat JAR not found. Run "npm run build" first.');
      process.exit(1);
    }
    const javaBin = javaHome ? path.join(javaHome, 'bin', isWindows ? 'java.exe' : 'java') : 'java';
    runCommand(javaBin, ['-jar', fatJar], env);
    break;
  }
  case 'test':
    runCommand(mvnw, [CLI_BUILD_PROP, 'test'], env);
    break;
  case 'type-check':
    runCommand(mvnw, [CLI_BUILD_PROP, 'test-compile'], env);
    break;
  case 'lint':
    runCommand(mvnw, [CLI_BUILD_PROP, 'checkstyle:check'], env);
    break;
  case 'format':
    runCommand(mvnw, [CLI_BUILD_PROP, 'spotless:apply'], env);
    break;
  case 'format-check':
    runCommand(mvnw, [CLI_BUILD_PROP, 'spotless:check'], env);
    break;
  default:
    console.error(`Unknown task "${task}". Expected: dev | build | start | test | type-check | lint | format`);
    process.exit(1);
}
