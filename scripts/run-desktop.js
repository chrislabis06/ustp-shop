const { spawn } = require('node:child_process')
const path = require('node:path')

const isWindows = process.platform === 'win32'
const wrapper = path.resolve(__dirname, isWindows ? '..\\mvnw.cmd' : '../mvnw')
const child = spawn(wrapper, ['javafx:run'], {
  cwd: path.resolve(__dirname, '..'),
  stdio: 'inherit',
  shell: isWindows,
})

child.on('error', (error) => {
  console.error(`Could not start the JavaFX desktop app: ${error.message}`)
  process.exitCode = 1
})

child.on('exit', (code, signal) => {
  if (signal) {
    process.kill(process.pid, signal)
    return
  }
  process.exitCode = code ?? 1
})
