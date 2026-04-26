// 定义两个PWM引脚
const int pwmPin1 = 9;
const int pwmPin2 = 10;

// 定义固定的PWM占空比
const int fixedDutyCycle1 = 255; // 范围从0到255
const int fixedDutyCycle2 = 255;

void setup() {
  // 将引脚设置为输出模式
  pinMode(pwmPin1, OUTPUT);
  pinMode(pwmPin2, OUTPUT);

  // 输出固定的PWM占空比
  analogWrite(pwmPin1, fixedDutyCycle1);
  analogWrite(pwmPin2, fixedDutyCycle2);
}

void loop() {
  // 这里可以留空，因为PWM已经在setup函数中设置为固定值
}    


  