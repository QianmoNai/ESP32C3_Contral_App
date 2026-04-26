#include <Wire.h>
#include <Adafruit_PWMServoDriver.h>

// PCA9685 默认I2C地址
#define PCA9685_ADDRESS 0x40
// 舵机连接的PCA9685通道
#define SERVO_CHANNEL 0
// 舵机频率，一般为50Hz
#define SERVO_FREQ 50


// 舵机最小脉冲宽度，单位：微秒
#define SERVO_MIN_PULSE 120
// 舵机最大脉冲宽度，单位：微秒
#define SERVO_MAX_PULSE 560

// 创建PCA9685驱动对象
Adafruit_PWMServoDriver pwm = Adafruit_PWMServoDriver(PCA9685_ADDRESS);

void setup() {
    Serial.begin(9600);

    // 初始化PCA9685
    pwm.begin();
    // 设置PWM频率
    pwm.setPWMFreq(SERVO_FREQ);

    Serial.println("PCA9685初始化完成");
}

void loop() {
    // 舵机转动到0度
    moveServo(0);
    delay(1000);

    // 舵机转动到90度
    moveServo(45);
    delay(1000);

    // 舵机转动到180度
    moveServo(180);
    delay(1000);
}

// 控制舵机转动到指定角度的函数
void moveServo(int angle) {
    // 将角度映射到脉冲宽度
    int pulseWidth = map(angle, 0, 180, SERVO_MIN_PULSE, SERVO_MAX_PULSE);
    // 设置舵机对应的PWM通道输出脉冲
    pwm.setPWM(SERVO_CHANNEL, 0, pulseWidth);
}